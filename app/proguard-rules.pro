# WebView JavascriptInterface and WebChromeClient keep rules
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class * extends android.webkit.WebChromeClient {
    public void openFileChooser(...);
    public boolean onShowFileChooser(...);
}
-keepclassmembers class * extends android.webkit.WebViewClient {
    public ** *(...);
}