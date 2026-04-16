package com.example.appbctn.utils

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object HealthConnectFetcher {
    interface HealthSyncCallback {
        fun onSuccess(steps: Int, avgHeartRate: Int)
        fun onError(error: String)
    }

    @JvmStatic
    fun syncDataToday(context: Context, callback: HealthSyncCallback) {
        if (!HealthConnectManager.isSupported(context)) {
            callback.onError("Health Connect không khả dụng trên thiết bị này.")
            return
        }

        val client = HealthConnectClient.getOrCreate(context)
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Lấy thời gian từ 00:00 sáng hôm nay đến hiện tại
                val now = ZonedDateTime.now()
                val startOfDay = now.truncatedTo(ChronoUnit.DAYS)
                val timeRange = TimeRangeFilter.between(startOfDay.toInstant(), now.toInstant())

                // 1. Đọc số bước chân (Steps)
                val stepsRequest = ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = timeRange
                )
                val stepsResponse = client.readRecords(stepsRequest)
                var totalSteps = 0L
                for (record in stepsResponse.records) {
                    totalSteps += record.count
                }

                // 2. Đọc nhịp tim (Heart Rate)
                val hrRequest = ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = timeRange
                )
                val hrResponse = client.readRecords(hrRequest)
                var totalRates = 0L
                var countHR = 0
                for (record in hrResponse.records) {
                    for (sample in record.samples) {
                        totalRates += sample.beatsPerMinute
                        countHR++
                    }
                }
                
                val avgHeartRate = if (countHR > 0) (totalRates / countHR).toInt() else 0

                // Trả kết quả về Main Thread
                withContext(Dispatchers.Main) {
                    callback.onSuccess(totalSteps.toInt(), avgHeartRate)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    callback.onError("Lỗi lấy dữ liệu từ đồng hồ: ${e.message}")
                }
            }
        }
    }
}
