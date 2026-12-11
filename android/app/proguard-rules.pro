# Driver PostgreSQL JDBC perlu dipertahankan bila minify diaktifkan.
-keep class org.postgresql.** { *; }
-dontwarn org.postgresql.**
