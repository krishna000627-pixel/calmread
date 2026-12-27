# CalmRead release rules
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-dontwarn org.jsoup.nodes.**
