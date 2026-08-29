package com.animusai.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName="songs", indices=[Index("mediaId"),Index("size"),Index("title")])
data class SongEntity(
    @PrimaryKey(autoGenerate=true) val id:Long=0,
    val mediaId:Long, val uri:String, val volume:String, val path:String?,
    val title:String, val artist:String, val album:String, val duration:Long,
    val size:Long, val dateModified:Long, val mime:String, val hasCover:Boolean,
    val genre:String, val version:String, val sha256:String?=null,
    val favorite:Boolean=false, val exists:Boolean=true
)

@Entity(tableName="categories")
data class CategoryEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val name:String,val color:Long=0xFF8FA8FF)

@Entity(primaryKeys=["songId","categoryId"],tableName="song_categories")
data class SongCategoryCrossRef(val songId:Long,val categoryId:Long)

@Dao interface SongDao {
    @Query("SELECT * FROM songs WHERE exists=1 ORDER BY title COLLATE NOCASE") fun all():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 AND favorite=1 ORDER BY title COLLATE NOCASE") fun favorites():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 AND genre LIKE '%'||:g||'%' ORDER BY title COLLATE NOCASE") fun genre(g:String):Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 AND hasCover=:v ORDER BY title COLLATE NOCASE") fun cover(v:Boolean):Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 ORDER BY duration DESC") fun longest():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 ORDER BY duration ASC") fun shortest():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 ORDER BY dateModified DESC") fun newest():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 ORDER BY dateModified ASC") fun oldest():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 AND version!='Original' ORDER BY title COLLATE NOCASE") fun versions():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE exists=1 AND size IN (SELECT size FROM songs WHERE exists=1 GROUP BY size HAVING COUNT(*)>1) ORDER BY size DESC") fun duplicates():Flow<List<SongEntity>>
    @Query("SELECT * FROM songs WHERE mediaId=:id LIMIT 1") suspend fun byMediaId(id:Long):SongEntity?
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(s:SongEntity)
    @Query("UPDATE songs SET favorite=:v WHERE id=:id") suspend fun favorite(id:Long,v:Boolean)
    @Query("UPDATE songs SET sha256=:h WHERE id=:id") suspend fun hash(id:Long,h:String)
    @Query("UPDATE songs SET title=:t,artist=:a,album=:al,genre=:g WHERE id=:id") suspend fun edit(id:Long,t:String,a:String,al:String,g:String)
}
@Dao interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE") fun all():Flow<List<CategoryEntity>>
    @Insert suspend fun add(c:CategoryEntity):Long
    @Query("DELETE FROM categories WHERE id=:id") suspend fun delete(id:Long)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun link(x:SongCategoryCrossRef)
}
@Database(entities=[SongEntity::class,CategoryEntity::class,SongCategoryCrossRef::class],version=1,exportSchema=false)
abstract class AppDatabase:RoomDatabase(){
    abstract fun songs():SongDao
    abstract fun categories():CategoryDao
    companion object{
        @Volatile private var i:AppDatabase?=null
        fun get(c:Context)=i?:synchronized(this){i?:Room.databaseBuilder(c.applicationContext,AppDatabase::class.java,"animusai.db").build().also{i=it}}
    }
}
