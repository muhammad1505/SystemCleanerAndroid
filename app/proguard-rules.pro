# Nama enum di paket aplikasi dapat disimpan sebagai JSON, jadi jaga tetap utuh.
-keepclassmembers enum com.example.systemcleaner.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
