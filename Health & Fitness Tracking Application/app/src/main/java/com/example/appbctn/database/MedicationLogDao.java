package com.example.appbctn.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.appbctn.model.MedicationLog;
import java.util.List;

@Dao
public interface MedicationLogDao {
    @Insert
    void insert(MedicationLog log);

    @Update
    void update(MedicationLog log);

    @Query("SELECT * FROM medication_logs WHERE date = :date ORDER BY time ASC")
    List<MedicationLog> getLogsByDate(String date);

    @Query("DELETE FROM medication_logs WHERE id = :id")
    void delete(int id);
}
