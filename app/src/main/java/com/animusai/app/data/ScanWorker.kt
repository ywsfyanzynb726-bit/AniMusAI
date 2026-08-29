package com.animusai.app.data
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
class ScanWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p){
    override suspend fun doWork()=try{MusicScanner(applicationContext,AppDatabase.get(applicationContext).songs()).scan();Result.success()}catch(_:Exception){Result.retry()}
}
