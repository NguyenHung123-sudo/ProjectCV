package com.example.appbctn.database;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.appbctn.model.WeightEntry;
import java.util.List;

@Dao
public interface WeightEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(WeightEntry entry);

    @Delete
    void delete(WeightEntry entry);

    @Query("SELECT * FROM weight_entries ORDER BY date DESC LIMIT 30")
    LiveData<List<WeightEntry>> getLast30();

    @Query("SELECT * FROM weight_entries ORDER BY date DESC LIMIT 30")
    List<WeightEntry> getLast30Sync();

    @Query("SELECT * FROM weight_entries WHERE date = :date LIMIT 1")
    WeightEntry getByDate(String date);

    @Query("SELECT * FROM weight_entries ORDER BY date DESC LIMIT 1")
    WeightEntry getLatest();

    @Query("SELECT * FROM weight_entries WHERE date >= :startDate ORDER BY date ASC")
    List<WeightEntry> getEntriesFrom(String startDate);

    @Query("SELECT * FROM weight_entries WHERE date >= :startDate ORDER BY date ASC")
    LiveData<List<WeightEntry>> getEntriesFromLive(String startDate);
}
