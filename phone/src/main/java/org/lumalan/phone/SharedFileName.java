package org.lumalan.phone;
/** Metadata-only name resolver for exactly one already selected URI. Never reads a path or invents an original name. */
final class SharedFileName {
 enum Source { DISPLAY, DOCUMENT, TITLE, FALLBACK, MANUAL }
 static final class Result {final String name;final Source source;final boolean needsReview;Result(String n,Source s,boolean review){name=n;source=s;needsReview=review;}}
 static String extension(String name){if(name==null)return "";int dot=name.lastIndexOf('.');return dot>0&&name.substring(dot+1).matches("[A-Za-z0-9]{1,16}")?name.substring(dot+1):"";}
 private static String stem(String name){String ext=extension(name);return ext.isEmpty()?name:name.substring(0,name.length()-ext.length()-1);}
 static boolean opaque(String value){
  if(value==null||value.trim().isEmpty())return true;String n=stem(value.trim());
  return n.trim().matches("[0-9]+")||n.matches("[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}");
 }
 private static boolean meaningful(String value){
  if(value==null||value.trim().isEmpty()||opaque(value))return false;
  String n=stem(value.trim());return !n.matches("(?i)(file|document|video|photo|image|media|download|untitled)([ _-]*[0-9]+)?") && n.codePoints().anyMatch(Character::isLetter);
 }
 /** Match TV's conservative filename/UTF8 stem cap; preserve extension and codepoints. */
 static String sanitize(String name){
  if(name==null)return "";String safe=name.replaceAll("[^\\p{L}\\p{M}\\p{N} ._()\\-]","_").replaceAll("^[. ]+|[. ]+$","");
  if(safe.isEmpty())return "";String ext=extension(safe);String suffix=ext.isEmpty()?"":"."+ext;String head=stem(safe);int budget=128-suffix.length()-8,end=0;
  while(end<head.length()){int cp=head.codePointAt(end);int n=cp<0x80?1:cp<0x800?2:cp<0x10000?3:4;if(n>budget)break;budget-=n;end+=Character.charCount(cp);}
  String result=head.substring(0,end).replaceAll("[. ]+$","");return result.isEmpty()?"":result+suffix;
 }
 static String selectedDocumentLeaf(String docId){
  if(docId==null||docId.indexOf(0)>=0||docId.length()>4096)return null;
  int slash=Math.max(docId.lastIndexOf('/'),docId.lastIndexOf('\\'));String leaf=slash>=0?docId.substring(slash+1):docId.substring(docId.lastIndexOf(':')+1);
  return !extension(leaf).isEmpty()&&meaningful(leaf)?leaf:null;
 }
 private static boolean extensionConsistent(String candidate,String expected){String ext=extension(candidate);return expected.isEmpty()||(!ext.isEmpty()&&ext.equalsIgnoreCase(expected));}
 static Result resolve(String display,String docId,String mediaTitle,String mimeExtension,String fallback){
  String raw=display==null?"":display.trim(),actual=sanitize(raw);
  boolean missing=actual.isEmpty();if(!missing&&!opaque(raw))return new Result(actual,Source.DISPLAY,false);
  String expected=extension(raw);if(expected.isEmpty()&&mimeExtension!=null&&mimeExtension.matches("[A-Za-z0-9]{1,16}"))expected=mimeExtension;
  String leaf=selectedDocumentLeaf(docId);
  if(leaf!=null&&extensionConsistent(leaf,expected)){String n=sanitize(leaf);if(!n.isEmpty())return new Result(n,Source.DOCUMENT,false);}
  if(meaningful(mediaTitle)){
   String title=mediaTitle.trim(),ext=extension(title);
   // Media TITLE can differ from the source filename; mark it explicitly as a suggestion.
   if(ext.isEmpty()&&!expected.isEmpty())title=title+"."+expected;
   if(extensionConsistent(title,expected)){String n=sanitize(title);if(!n.isEmpty())return new Result(n,Source.TITLE,true);}
  }
  if(!missing)return new Result(actual,Source.DISPLAY,true);
  String n=sanitize(fallback);if(n.isEmpty())n="file";
  if(extension(n).isEmpty()&&!expected.isEmpty())n=sanitize(n+"."+expected);
  return new Result(n,Source.FALLBACK,true);
 }
 static String rename(String input,String previous){
  String n=sanitize(input);if(n.isEmpty()||n.equals(".")||n.equals(".."))return null;
  String before=extension(previous);String after=extension(n);
  // Explicit rename can change basename, but a missing extension keeps the original media extension.
  if(!before.isEmpty()&&!after.isEmpty()&&!after.equalsIgnoreCase(before))return null;
  if(after.isEmpty()&&!before.isEmpty())n=sanitize(n+"."+before);
  return n.isEmpty()?null:n;
 }
}
