package com.animusai.app.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class MusicScanner(private val c:Context,private val dao:SongDao){
    suspend fun scan(excluded:Set<String>=emptySet()):Int=withContext(Dispatchers.IO){
        var n=0
        val p=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,MediaStore.Audio.Media.SIZE,MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.MIME_TYPE,MediaStore.Audio.Media.DATA)
        c.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,p,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",null,null)?.use{q->
            val ix=p.associateWith{q.getColumnIndex(it)}
            while(q.moveToNext()){
                val path=q.getString(ix[MediaStore.Audio.Media.DATA]!!)
                if(excluded.any{path?.contains(it,true)==true}) continue
                val id=q.getLong(ix[MediaStore.Audio.Media._ID]!!)
                val old=dao.byMediaId(id)
                val title=q.getString(ix[MediaStore.Audio.Media.TITLE]!!)?.takeIf{it.isNotBlank()}?:q.getString(ix[MediaStore.Audio.Media.DISPLAY_NAME]!!)
                val artist=q.getString(ix[MediaStore.Audio.Media.ARTIST]!!).orEmpty().ifBlank{"Unknown"}
                val album=q.getString(ix[MediaStore.Audio.Media.ALBUM]!!).orEmpty().ifBlank{"Unknown"}
                val uri=ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,id).toString()
                dao.upsert(SongEntity(old?.id?:0,id,uri,"external",path,title,artist,album,
                    q.getLong(ix[MediaStore.Audio.Media.DURATION]!!),q.getLong(ix[MediaStore.Audio.Media.SIZE]!!),
                    q.getLong(ix[MediaStore.Audio.Media.DATE_MODIFIED]!!),
                    q.getString(ix[MediaStore.Audio.Media.MIME_TYPE]!!) ?:"audio/*",
                    cover(uri),guessGenre("$title $artist $path"),version(title),old?.sha256,old?.favorite?:false,true))
                n++
            }
        };n
    }
    private fun cover(uri:String)=try{MediaMetadataRetriever().let{r->r.setDataSource(c,android.net.Uri.parse(uri));val x=r.embeddedPicture!=null;r.release();x}}catch(_:Exception){false}
    private fun guessGenre(s:String)=s.lowercase().let{if(it.contains("funk")||it.contains("phonk"))"Funk" else if(it.contains("rap")||it.contains("hip hop")||it.contains("رپ"))"Iranian Rap" else "Unknown"}
    private fun version(s:String)=s.lowercase().let{when{it.contains("super slowed")||it.contains("superslowed")->"Super Slowed";it.contains("slowed")->"Slowed";it.contains("sped up")||it.contains("speed up")->"Sped Up";it.contains("nightcore")->"Nightcore";it.contains("remix")->"Remix";it.contains("reverb")->"Reverb";it.contains("edit")->"Edit";else->"Original"}}
    suspend fun hash(song:SongEntity)=withContext(Dispatchers.IO){try{
        val d=MessageDigest.getInstance("SHA-256")
        c.contentResolver.openInputStream(android.net.Uri.parse(song.uri))?.use{input->val b=ByteArray(65536);var n:Int;while(input.read(b).also{n=it}>0)d.update(b,0,n)}
        dao.hash(song.id,d.digest().joinToString(""){"%02x".format(it)})
    }catch(_:Exception){}}
}
