"""Local, portable JDK selection. No network, shell, credentials, devices or builds."""
from pathlib import Path
import os
import re
import shutil
import subprocess


class JdkError(RuntimeError):
    pass


def resolve_jdk(java_home, *, which=shutil.which, windows=(os.name == "nt")):
    """Explicit JAVA_HOME is authoritative, otherwise use one canonical javac sibling."""
    suffix = ".exe" if windows else ""
    if java_home is not None:
        if not java_home.strip():
            raise JdkError("JAVA_HOME is empty; set it to a local JDK 17+ directory.")
        explicit_bin = Path(java_home).expanduser() / "bin"
        compiler = explicit_bin / ("javac" + suffix)
        if not compiler.is_file() or not (explicit_bin / ("java" + suffix)).is_file():
            raise JdkError("JAVA_HOME must point to a JDK containing bin/java and bin/javac.")
    else:
        found = which("javac")
        if not found:
            raise JdkError("Set JAVA_HOME to a local JDK 17+ or put its javac on PATH.")
        compiler = Path(found)
    try:
        compiler = compiler.resolve(strict=True)
        # Explicit JAVA_HOME must contain both tools; no mismatched link can override it.
        # Without JAVA_HOME choose the java beside canonical javac, not unrelated PATH java.
        chosen_bin = explicit_bin.resolve(strict=True) if java_home is not None else compiler.parent
        runtime = (chosen_bin / ("java" + suffix)).resolve(strict=True)
    except (OSError, RuntimeError):
        raise JdkError("The selected javac has no usable sibling java executable.") from None
    if not compiler.is_file() or not runtime.is_file() or runtime.parent != chosen_bin or compiler.parent != chosen_bin:
        raise JdkError("The selected java and javac must belong to the same JDK bin directory.")
    # Reject PATH batch/script wrappers, including renamed canonical targets.
    tool_names = (runtime.name, compiler.name)
    expected = ("java" + suffix, "javac" + suffix)
    if windows:
        tool_names = tuple(name.casefold() for name in tool_names)
    if tool_names != expected:
        raise JdkError("Select canonical java/javac executables, not batch files or wrappers.")
    return runtime, compiler


def version_major(output, kind):
    if kind == "java":
        pattern = r'(?m)^(?:openjdk|java) version "?([0-9]+)(?:\.([0-9]+))?'
    elif kind == "javac":
        pattern = r'(?m)^javac ([0-9]+)(?:\.([0-9]+))?'
    else:
        raise JdkError("Unknown JDK tool.")
    match = re.search(pattern, output)
    if not match:
        raise JdkError(f"Cannot identify {kind} version.")
    first, second = int(match[1]), match[2]
    return int(second) if first == 1 and second is not None else first


def validate_versions(java_output, javac_output):
    j, c = version_major(java_output, "java"), version_major(javac_output, "javac")
    if j < 17 or c < 17:
        raise JdkError("The selected JDK must be version 17 or newer.")
    if j != c:
        raise JdkError("The selected java and javac versions differ.")
    return j


def clean_child_env():
    # Avoid injected JVM flags/agents/classpaths and avoid printing their values.
    env = os.environ.copy()
    for name in ("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "JDK_JAVAC_OPTIONS", "_JAVA_OPTIONS", "CLASSPATH"):
        env.pop(name, None)
    env["PYTHONDONTWRITEBYTECODE"] = "1"
    return env


def probe_jdk(runtime, compiler, env):
    outputs = []
    for tool, kind in ((runtime, "java"), (compiler, "javac")):
        try:
            result = subprocess.run([str(tool), "-version"], shell=False, env=env,
                                    capture_output=True, text=True,
                                    encoding="utf-8", errors="replace", timeout=15)
        except (OSError, subprocess.TimeoutExpired):
            raise JdkError(f"Could not run the selected {kind} version check.") from None
        if result.returncode:
            raise JdkError(f"The selected {kind} version check failed (exit {result.returncode}).")
        outputs.append(result.stdout + "\n" + result.stderr)
    return validate_versions(*outputs)
