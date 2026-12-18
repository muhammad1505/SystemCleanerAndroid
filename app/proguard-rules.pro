# Nama enum di paket aplikasi dapat disimpan sebagai JSON, jadi jaga tetap utuh.
-keepclassmembers enum com.example.systemcleaner.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Worker diinstansiasi WorkManager lewat reflection.
-keep class com.example.systemcleaner.data.AutoMaintenanceWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Layanan aksesibilitas dibuat oleh sistem lewat reflection.
-keep class com.example.systemcleaner.data.CacheAutoClearService {
    public <init>();
}
