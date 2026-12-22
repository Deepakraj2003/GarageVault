package com.garagevault.app.data.backup

import android.content.Context
import android.net.Uri
import com.garagevault.app.data.db.AppDatabase
import com.garagevault.app.data.model.DocumentItem
import com.garagevault.app.data.model.DocumentVersion
import com.garagevault.app.data.model.RecurrenceType
import com.garagevault.app.data.model.Reminder
import com.garagevault.app.data.model.Vehicle
import com.garagevault.app.data.model.VehicleDetail
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(
    private val context: Context,
    private val db: AppDatabase
) {
    suspend fun exportTo(outputUri: Uri) {
        val vehicles = db.vehicleDao().getAllOnce()
        val documents = db.documentDao().getAllDocumentsOnce()
        val versions = db.documentDao().getAllVersionsOnce()
        val reminders = db.reminderDao().getPending()
        val details = db.vehicleDetailDao().getAllOnce()

        val manifest = JSONObject()

        val vehiclesArr = JSONArray()
        for (v in vehicles) {
            vehiclesArr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("name", v.name)
                    put("plateNumber", v.plateNumber)
                    put("make", v.make)
                    put("model", v.model)
                    put("year", v.year)
                    put("photoFile", v.photoPath?.let { "photos/${v.id}_${File(it).name}" } ?: "")
                }
            )
        }
        manifest.put("vehicles", vehiclesArr)

        val docsArr = JSONArray()
        for (d in documents) {
            docsArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("vehicleId", d.vehicleId)
                    put("category", d.category)
                    put("title", d.title)
                }
            )
        }
        manifest.put("documents", docsArr)

        val versionsArr = JSONArray()
        for (v in versions) {
            versionsArr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("documentId", v.documentId)
                    put("versionNumber", v.versionNumber)
                    put("fileName", v.fileName)
                    put("mimeType", v.mimeType)
                    put("sizeBytes", v.sizeBytes)
                    put("zipFile", "files/${v.id}_${v.fileName}")
                }
            )
        }
        manifest.put("versions", versionsArr)

        val remindersArr = JSONArray()
        for (r in reminders) {
            remindersArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("vehicleId", r.vehicleId)
                    put("title", r.title)
                    put("notes", r.notes)
                    put("dueDate", r.dueDate)
                    put("recurrence", r.recurrence.name)
                    put("customDays", r.customDays)
                }
            )
        }
        manifest.put("reminders", remindersArr)

        val detailsArr = JSONArray()
        for (d in details) {
            detailsArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("vehicleId", d.vehicleId)
                    put("label", d.label)
                    put("value", d.value)
                    put("sortOrder", d.sortOrder)
                }
            )
        }
        manifest.put("details", detailsArr)

        context.contentResolver.openOutputStream(outputUri)?.use { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString().toByteArray())
                zip.closeEntry()

                for (v in versions) {
                    val file = File(v.filePath)
                    if (file.exists()) {
                        zip.putNextEntry(ZipEntry("files/${v.id}_${v.fileName}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                for (v in vehicles) {
                    val photo = v.photoPath
                    if (!photo.isNullOrBlank()) {
                        val file = File(photo)
                        if (file.exists()) {
                            zip.putNextEntry(ZipEntry("photos/${v.id}_${file.name}"))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
        }
    }

    suspend fun importFrom(inputUri: Uri) {
        val entries = mutableMapOf<String, ByteArray>()
        context.contentResolver.openInputStream(inputUri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        entries[entry.name] = zip.readBytes()
                    }
                    entry = zip.nextEntry
                }
            }
        }

        val manifestBytes = entries["manifest.json"] ?: return
        val manifest = JSONObject(String(manifestBytes))

        val vehicleIdMap = mutableMapOf<Long, Long>()
        val documentIdMap = mutableMapOf<Long, Long>()

        val vehiclesArr = manifest.optJSONArray("vehicles") ?: JSONArray()
        for (i in 0 until vehiclesArr.length()) {
            val obj = vehiclesArr.getJSONObject(i)
            val oldId = obj.getLong("id")
            val photoFile = obj.optString("photoFile", "")
            var photoPath: String? = null
            if (photoFile.isNotBlank() && entries.containsKey(photoFile)) {
                val dest = File(context.filesDir, "vehicles/$oldId").apply { mkdirs() }
                val outFile = File(dest, File(photoFile).name)
                outFile.writeBytes(entries[photoFile]!!)
                photoPath = outFile.absolutePath
            }
            val newId = db.vehicleDao().upsert(
                Vehicle(
                    name = obj.getString("name"),
                    plateNumber = obj.getString("plateNumber"),
                    make = obj.optString("make", ""),
                    model = obj.optString("model", ""),
                    year = obj.optString("year", ""),
                    photoPath = photoPath
                )
            )
            vehicleIdMap[oldId] = newId
        }

        val docsArr = manifest.optJSONArray("documents") ?: JSONArray()
        for (i in 0 until docsArr.length()) {
            val obj = docsArr.getJSONObject(i)
            val oldId = obj.getLong("id")
            val oldVehicleId = obj.getLong("vehicleId")
            val newVehicleId = vehicleIdMap[oldVehicleId] ?: continue
            val newId = db.documentDao().upsert(
                DocumentItem(
                    vehicleId = newVehicleId,
                    category = obj.getString("category"),
                    title = obj.getString("title")
                )
            )
            documentIdMap[oldId] = newId
        }

        val versionsArr = manifest.optJSONArray("versions") ?: JSONArray()
        for (i in 0 until versionsArr.length()) {
            val obj = versionsArr.getJSONObject(i)
            val oldDocumentId = obj.getLong("documentId")
            val newDocumentId = documentIdMap[oldDocumentId] ?: continue
            val zipFile = obj.getString("zipFile")
            val bytes = entries[zipFile] ?: continue
            val fileName = obj.getString("fileName")
            val versionNumber = obj.getInt("versionNumber")
            val dir = File(context.filesDir, "vehicles/${vehicleIdFor(newDocumentId)}/documents/$newDocumentId")
                .apply { mkdirs() }
            val outFile = File(dir, "v${versionNumber}_$fileName")
            outFile.writeBytes(bytes)
            db.documentDao().insertVersion(
                DocumentVersion(
                    documentId = newDocumentId,
                    versionNumber = versionNumber,
                    fileName = fileName,
                    filePath = outFile.absolutePath,
                    mimeType = obj.getString("mimeType"),
                    sizeBytes = obj.getLong("sizeBytes")
                )
            )
        }

        val remindersArr = manifest.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until remindersArr.length()) {
            val obj = remindersArr.getJSONObject(i)
            val oldVehicleId = obj.getLong("vehicleId")
            val newVehicleId = vehicleIdMap[oldVehicleId] ?: continue
            db.reminderDao().upsert(
                Reminder(
                    vehicleId = newVehicleId,
                    title = obj.getString("title"),
                    notes = obj.optString("notes", ""),
                    dueDate = obj.getLong("dueDate"),
                    recurrence = RecurrenceType.entries.firstOrNull {
                        it.name == obj.optString("recurrence", "NONE")
                    } ?: RecurrenceType.NONE,
                    customDays = obj.optInt("customDays", 0)
                )
            )
        }

        val detailsArr = manifest.optJSONArray("details") ?: JSONArray()
        for (i in 0 until detailsArr.length()) {
            val obj = detailsArr.getJSONObject(i)
            val oldVehicleId = obj.getLong("vehicleId")
            val newVehicleId = vehicleIdMap[oldVehicleId] ?: continue
            db.vehicleDetailDao().upsert(
                VehicleDetail(
                    vehicleId = newVehicleId,
                    label = obj.getString("label"),
                    value = obj.getString("value"),
                    sortOrder = obj.optInt("sortOrder", 0)
                )
            )
        }
    }

    private suspend fun vehicleIdFor(documentId: Long): Long =
        db.documentDao().getById(documentId)?.vehicleId ?: 0L
}
