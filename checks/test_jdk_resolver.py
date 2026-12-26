"""Deterministic pure resolver checks; fake filesystem only, no JDK process is run."""
import pathlib
import sys
import tempfile
import unittest

sys.dont_write_bytecode = True
from jdk_tools import JdkError, resolve_jdk, validate_versions, version_major


class ResolverChecks(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="lumalan-jdk-resolver-")
        self.addCleanup(self.temp.cleanup)
        self.root = pathlib.Path(self.temp.name)

    def make_jdk(self, name, windows=False, java=True, javac=True):
        home = self.root / name
        bin_dir = home / "bin"
        bin_dir.mkdir(parents=True)
        ext = ".exe" if windows else ""
        if java:
            (bin_dir / ("java" + ext)).touch()
        if javac:
            (bin_dir / ("javac" + ext)).touch()
        return home

    def test_explicit_home_is_authoritative(self):
        good = self.make_jdk("JDK home")
        runtime, compiler = resolve_jdk(str(good), which=lambda _: self.fail("PATH consulted"), windows=False)
        self.assertEqual(runtime, (good / "bin/java").resolve())
        self.assertEqual(compiler, (good / "bin/javac").resolve())

    def test_invalid_explicit_home_does_not_fallback(self):
        good = self.make_jdk("good")
        with self.assertRaises(JdkError):
            resolve_jdk(str(self.root / "missing"), which=lambda _: str(good / "bin/javac"), windows=False)
        with self.assertRaises(JdkError):
            resolve_jdk("", which=lambda _: self.fail("PATH consulted"), windows=False)
        no_java = self.make_jdk("configured compiler only", java=False)
        with self.assertRaises(JdkError):
            resolve_jdk(str(no_java), which=lambda _: self.fail("PATH consulted"), windows=False)

    def test_path_ignores_unrelated_java(self):
        good = self.make_jdk("compiler")
        other = self.make_jdk("runtime")
        calls = []
        def which(tool):
            calls.append(tool)
            return str(good / "bin/javac") if tool == "javac" else str(other / "bin/java")
        runtime, compiler = resolve_jdk(None, which=which, windows=False)
        self.assertEqual(calls, ["javac"])
        self.assertEqual(runtime.parent, compiler.parent)

    def test_windows_executables_and_spaces(self):
        good = self.make_jdk("Windows JDK", windows=True)
        runtime, compiler = resolve_jdk(str(good), windows=True)
        self.assertEqual(runtime.name, "java.exe")
        self.assertEqual(compiler.name, "javac.exe")

    def test_noncanonical_path_wrappers_fail(self):
        for windows, name in [(True, "javac.cmd"), (True, "javac.bat"), (False, "javac-wrapper")]:
            with self.subTest(windows=windows, name=name):
                home = self.make_jdk("wrapper-"+name, windows=windows, javac=False)
                wrapper = home / "bin" / name
                wrapper.touch()
                with self.assertRaises(JdkError):
                    resolve_jdk(None, which=lambda _: str(wrapper), windows=windows)

    def test_missing_sibling_fails(self):
        bad = self.make_jdk("no runtime", java=False)
        with self.assertRaises(JdkError):
            resolve_jdk(None, which=lambda _: str(bad / "bin/javac"), windows=False)

    def test_missing_compiler_fails(self):
        with self.assertRaises(JdkError):
            resolve_jdk(None, which=lambda _: None, windows=False)

    def test_accept_minimum_and_newer(self):
        self.assertEqual(validate_versions('openjdk version "17.0.12"', 'javac 17.0.12'), 17)
        self.assertEqual(validate_versions('java version "25-ea"', 'javac 25-ea'), 25)

    def test_reject_old_mixed_and_malformed_version(self):
        self.assertEqual(version_major('java version "1.8.0_392"', "java"), 8)
        for j, c in [('java version "1.8.0_392"', 'javac 1.8.0_392'),
                     ('openjdk version "17.0.12"', 'javac 21.0.1'),
                     ('unexpected', 'javac 17')]:
            with self.subTest(j=j, c=c), self.assertRaises(JdkError):
                validate_versions(j, c)


if __name__ == "__main__":
    unittest.main()
