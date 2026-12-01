package com.productratelist.drive

import android.content.Context
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import com.productratelist.data.Product
import org.json.JSONArray
import org.json.JSONObject

/** Reads/writes one JSON file inside the user's private Drive appDataFolder. */
class DriveBackup(private val context: Context) {

    private fun drive(email: String): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_APPDATA)
        )
        credential.selectedAccountName = email
        return Drive.Builder(AndroidHttp.newCompatibleTransport(), GsonFactory.getDefaultInstance(), credential)
            .setApplicationName("Product Rate List")
            .build()
    }

    private fun findFileId(drive: Drive): String? =
        drive.files().list()
            .setSpaces("appDataFolder")
            .setQ("name = '$FILE_NAME'")
            .setFields("files(id)")
            .execute()
            .files
            ?.firstOrNull()
            ?.id

    /** Blocking. Returns null when no backup exists yet. */
    fun download(email: String): List<Product>? {
        val d = drive(email)
        val id = findFileId(d) ?: return null
        val text = d.files().get(id).executeMediaAsInputStream()
            .bufferedReader().use { it.readText() }
        return fromJson(text)
    }

    /** Blocking. Creates or overwrites the backup file. */
    fun upload(email: String, products: List<Product>) {
        val d = drive(email)
        val content = ByteArrayContent("application/json", toJson(products).toByteArray())
        val id = findFileId(d)
        if (id == null) {
            val meta = File().setName(FILE_NAME).setParents(listOf("appDataFolder"))
            d.files().create(meta, content).setFields("id").execute()
        } else {
            d.files().update(id, File(), content).execute()
        }
    }

    private fun toJson(list: List<Product>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("company", it.company)
                    .put("purchaseRate", it.purchaseRate)
                    .put("saleRate", it.saleRate)
                    .put("unitCartonRate", it.unitCartonRate)
                    .put("updatedAt", it.updatedAt)
                    .put("isDeleted", it.isDeleted)
            )
        }
        return JSONObject().put("version", 1).put("products", arr).toString()
    }

    private fun fromJson(text: String): List<Product> {
        val arr = JSONObject(text).getJSONArray("products")
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Product(
                id = o.getString("id"),
                name = o.getString("name"),
                company = o.getString("company"),
                purchaseRate = o.getDouble("purchaseRate"),
                saleRate = o.getDouble("saleRate"),
                unitCartonRate = o.getDouble("unitCartonRate"),
                updatedAt = o.getLong("updatedAt"),
                isDeleted = o.optBoolean("isDeleted", false)
            )
        }
    }

    private companion object {
        const val FILE_NAME = "product_rate_list_backup.json"
    }
}
