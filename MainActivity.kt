package com.sahil.share

import android.app.Activity
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.integration.android.IntentIntegrator
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(0, TimeUnit.SECONDS).build()
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var serverInput: EditText
    private var token = ""
    private var server = ""
    private val pickFile = 501

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8,13,24)
        showHome()
    }

    private fun baseUi(title: String) {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22,24,22,24); setBackgroundColor(Color.rgb(8,13,24)) }
        val sc = ScrollView(this); sc.addView(root)
        setContentView(sc)
        val heading = TextView(this).apply { text = title; textSize = 28f; setTextColor(Color.rgb(230,184,65)); gravity = Gravity.CENTER; setPadding(0,10,0,22) }
        root.addView(heading)
        status = TextView(this).apply { text = "SAHIL SHARE v1.5.1 • Created by SAHIL"; textSize=14f; setTextColor(Color.LTGRAY); gravity=Gravity.CENTER; setPadding(0,8,0,18) }
        root.addView(status)
    }

    private fun button(label: String, action: () -> Unit) {
        val b = Button(this).apply { text=label; isAllCaps=false; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(25,92,123))); setOnClickListener { action() } }
        root.addView(b, LinearLayout.LayoutParams(-1,-2).apply { setMargins(0,7,0,7) })
    }
    private fun text(value: String, size: Float=15f): TextView = TextView(this).apply { text=value; textSize=size; setTextColor(Color.WHITE); setPadding(4,8,4,8) }
    private fun showHome() {
        baseUi("SAHIL SHARE")
        root.addView(text("دو موبائل کے درمیان فائلیں شیئر کریں۔ دونوں موبائل ایک ہی Wi‑Fi یا Hotspot سے منسلک ہوں۔"))
        serverInput = EditText(this).apply { hint="Server address مثال: http://192.168.8.143:8001"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE); setSingleLine(true); setText("http://192.168.8.143:8001") }
        root.addView(serverInput)
        button("سرور چیک کریں", ::checkServer)
        button("QR کوڈ بنائیں (Server Phone)", ::createPair)
        button("QR اسکین کریں (Client Phone)") { IntentIntegrator(this).setDesiredBarcodeFormats(IntentIntegrator.QR_CODE).setPrompt("SAHIL SHARE QR اسکین کریں").setBeepEnabled(false).initiateScan() }
        button("فائلیں دیکھیں / ڈاؤن لوڈ کریں", ::listFiles)
        button("فائل بھیجیں", ::chooseFile)
        button("Logout") { token=""; status.text="Logout ہوگیا" }
    }
    private fun call(req: Request): Response = http.newCall(req).execute()
    private fun checkServer() { server=serverInput.text.toString().trim().trimEnd('/'); if(server.isBlank()) return
        status.text="سرور چیک ہو رہا ہے…"
        Thread { try { call(Request.Builder().url("$server/health").get().build()).use { r -> val s=if(r.isSuccessful) "سرور ٹھیک ہے: ${r.body?.string()}" else "HTTP ${r.code}"; runOnUiThread { status.text=s } } } catch(e:Exception) { runOnUiThread { status.text="کنکشن ناکام: ${e.message}" } } }.start()
    }
    private fun createPair() {
        server=serverInput.text.toString().trim().trimEnd('/'); status.text="QR تیار ہو رہا ہے…"
        Thread { try { call(Request.Builder().url("$server/pair/create").post("{}".toRequestBody("application/json".toMediaType())).build()).use { r ->
            val body=r.body?.string().orEmpty(); if(!r.isSuccessful) throw Exception(body)
            val obj=JSONObject(body); val payload=obj.getJSONObject("pairing_data").toString(); val matrix=MultiFormatWriter().encode(payload,BarcodeFormat.QR_CODE,700,700)
            val bmp=Bitmap.createBitmap(700,700,Bitmap.Config.RGB_565); for(x in 0 until 700) for(y in 0 until 700) bmp.setPixel(x,y,if(matrix[x,y]) Color.BLACK else Color.WHITE)
            runOnUiThread { baseUi("دوسرے موبائل سے اسکین کریں"); val image=ImageView(this).apply { setImageBitmap(bmp); adjustViewBounds=true }; root.addView(image, LinearLayout.LayoutParams(-1,700)); root.addView(text("یہ QR صرف 5 منٹ کے لیے فعال ہے۔",16f)); button("واپس") { showHome() } }
        } } catch(e:Exception) { runOnUiThread { status.text="QR بنانے میں مسئلہ: ${e.message}" } } }.start()
    }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) { val scan=IntentIntegrator.parseActivityResult(requestCode,resultCode,data); if(scan!=null) { if(scan.contents!=null) joinPair(scan.contents); return }; super.onActivityResult(requestCode,resultCode,data) }
    private fun joinPair(raw:String) {
        Thread { try { val p=JSONObject(raw); if(p.optString("project")!="SAHIL SHARE") throw Exception("غلط QR کوڈ")
            server=p.getString("server").trimEnd('/'); val payload=JSONObject().put("session_id",p.getString("session_id")).put("token",p.getString("token"))
            call(Request.Builder().url("$server/pair/join").post(payload.toString().toRequestBody("application/json".toMediaType())).build()).use { r -> val b=r.body?.string().orEmpty(); if(!r.isSuccessful) throw Exception(b); token=JSONObject(b).getString("access_token") }
            runOnUiThread { status.text="Pairing کامیاب! اب فائلیں بھیج یا وصول کر سکتے ہیں۔" }
        } catch(e:Exception) { runOnUiThread { status.text="Pairing ناکام: ${e.message}" } } }.start()
    }
    private fun chooseFile() { val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type="*/*"; addCategory(Intent.CATEGORY_OPENABLE) }; startActivityForResult(i,pickFile) }
    private fun upload(uri:Uri) {
        if(token.isBlank()) { status.text="پہلے دوسرے موبائل کا QR اسکین کریں"; return }
        status.text="فائل تیار ہو رہی ہے…"
        Thread { try {
            val name=contentResolver.query(uri,null,null,null,null)?.use { c -> val ix=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if(c.moveToFirst() && ix>=0)c.getString(ix) else "shared_file" } ?: "shared_file"
            val temp=File(cacheDir,"upload_${System.currentTimeMillis()}"); contentResolver.openInputStream(uri)!!.use { input -> FileOutputStream(temp).use { out -> input.copyTo(out) } }
            val body=MultipartBody.Builder().setType(MultipartBody.FORM).addFormDataPart("file",name,temp.asRequestBody("application/octet-stream".toMediaType())).build()
            call(Request.Builder().url("$server/upload").header("X-Sahil-Token",token).post(body).build()).use { r -> val b=r.body?.string().orEmpty(); if(!r.isSuccessful) throw Exception(b); runOnUiThread { status.text="فائل کامیابی سے بھیج دی گئی: $name" } }; temp.delete()
        } catch(e:Exception) { runOnUiThread { status.text="Upload ناکام: ${e.message}" } } }.start()
    }
    private fun listFiles() { if(token.isBlank()) { status.text="پہلے QR Pairing کریں"; return }; status.text="فائلیں لوڈ ہو رہی ہیں…"
        Thread { try { call(Request.Builder().url("$server/files").header("X-Sahil-Token",token).get().build()).use { r -> val b=r.body?.string().orEmpty(); if(!r.isSuccessful) throw Exception(b); val arr=JSONObject(b).getJSONArray("files"); val lines=(0 until arr.length()).map { val f=arr.getJSONObject(it); "${f.getString("filename")}  •  ${f.getLong("size")} bytes  •  ${f.getString("file_id")}" }; runOnUiThread { baseUi("Shared Files"); if(lines.isEmpty()) root.addView(text("ابھی کوئی فائل نہیں")); lines.forEachIndexed { i,line -> root.addView(text(line)); val id=arr.getJSONObject(i).getString("file_id"); button("Download: ${arr.getJSONObject(i).getString("filename")}") { download(id,arr.getJSONObject(i).getString("filename")) } }; button("واپس") { showHome() } } } } catch(e:Exception) { runOnUiThread { status.text="فائلیں نہیں ملیں: ${e.message}" } } }.start()
    }
    private fun download(id:String,name:String) { Thread { try { call(Request.Builder().url("$server/download/$id").header("X-Sahil-Token",token).get().build()).use { r -> if(!r.isSuccessful) throw Exception("HTTP ${r.code}"); val file=File(getExternalFilesDir(null),name); r.body!!.byteStream().use { input -> file.outputStream().use { input.copyTo(it) } }; runOnUiThread { status.text="Download مکمل: ${file.absolutePath}" } } } catch(e:Exception) { runOnUiThread { status.text="Download ناکام: ${e.message}" } } }.start() }
}
