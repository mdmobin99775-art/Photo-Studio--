package com.mohsin.photostudio

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.io.OutputStream
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private var source: Bitmap? = null
    private var preview: ImageView? = null

    private var selectedPreset = "পাসপোর্ট (৩৫ × ৪৫ মিমি)"

    private val presets = listOf(
        "পাসপোর্ট (৩৫ × ৪৫ মিমি)",
        "ভিসা (২ × ২ ইঞ্চি)",
        "আইডি কার্ড (৩৫ × ৪৫ মিমি)",
        "স্ট্যাম্প (২৫ × ৩০ মিমি)",
        "কাস্টম (৪০০ × ৫০০ পিক্সেল)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {

        val scroll = ScrollView(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.rgb(248, 249, 252))
        }

        scroll.addView(layout)
        setContentView(scroll)

        val title = TextView(this).apply {
            text = "Mohsin Photo Studio"
            textSize = 25f
            setTextColor(Color.rgb(35, 48, 70))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 8)
        }

        layout.addView(title)

        val subtitle = TextView(this).apply {
            text = "আপনার ব্যক্তিগত ফটো স্টুডিও • অফলাইন টুল"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }

        layout.addView(subtitle)

        val choose = button("গ্যালারি থেকে ছবি নির্বাচন করুন") {
            pickImage()
        }

        layout.addView(choose)

        val spinner = Spinner(this)

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            presets
        )

        spinner.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {}

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    selectedPreset = presets[position]
                }
            }

        layout.addView(spinner)

        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.WHITE)
        }

        layout.addView(
            preview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                620
            ).apply {
                setMargins(0, 22, 0, 18)
            }
        )

        layout.addView(
            button("সাদা ব্যাকগ্রাউন্ডে তৈরি করুন") {
                makeWhitePreview()
            }
        )

        layout.addView(
            button("ছবি সংরক্ষণ করুন (JPG)") {
                saveImage()
            }
        )

        val note = TextView(this).apply {
            text = "নোট: এই সংস্করণে সাদা ক্যানভাসে ছবি বসানো ও সাইজ অনুযায়ী রপ্তানি করা যায়। স্বয়ংক্রিয় AI ব্যাকগ্রাউন্ড কাটআউট এখনো যুক্ত করা হয়নি।"
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(4, 20, 4, 8)
        }

        layout.addView(note)
    }

    private fun button(
        label: String,
        action: () -> Unit
    ) = Button(this).apply {

        text = label
        textSize = 16f
        isAllCaps = false

        setOnClickListener {
            action()
        }

        setPadding(8, 14, 8, 14)
    }

    private fun pickImage() {

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }

        startActivityForResult(intent, 100)
    }

    @Deprecated("Legacy callback kept for broad device compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == Activity.RESULT_OK) {

            data?.data?.let { uri ->

                contentResolver.openInputStream(uri)?.use { input ->

                    source = BitmapFactory.decodeStream(input)
                    preview?.setImageBitmap(source)

                }
            }
        }
    }

    private fun outputSize(): Pair<Int, Int> = when {

        selectedPreset.startsWith("ভিসা") ->
            600 to 600

        selectedPreset.startsWith("স্ট্যাম্প") ->
            300 to 360

        selectedPreset.startsWith("কাস্টম") ->
            400 to 500

        else ->
            413 to 531
    }

    private fun renderedBitmap(): Bitmap? {

        val original = source ?: return null

        val (w, h) = outputSize()

        val out = Bitmap.createBitmap(
            w,
            h,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(out)

        canvas.drawColor(Color.WHITE)

        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG or
            Paint.FILTER_BITMAP_FLAG
        )

        val scale = minOf(
            w.toFloat() / original.width,
            h.toFloat() / original.height
        )

        val dw = (original.width * scale).roundToInt()
        val dh = (original.height * scale).roundToInt()

        val left = (w - dw) / 2
        val top = (h - dh) / 2

        canvas.drawBitmap(
            original,
            null,
            Rect(left, top, left + dw, top + dh),
            paint
        )

        return out
    }

    private fun makeWhitePreview() {

        val bitmap = renderedBitmap()

        if (bitmap == null) {

            Toast.makeText(
                this,
                "আগে একটি ছবি নির্বাচন করুন",
                Toast.LENGTH_SHORT
            ).show()

        } else {

            preview?.setImageBitmap(bitmap)

            Toast.makeText(
                this,
                "প্রিভিউ তৈরি হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun saveImage() {

        val bitmap = renderedBitmap()

        if (bitmap == null) {

            Toast.makeText(
                this,
                "আগে একটি ছবি নির্বাচন করুন",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val values = ContentValues().apply {

            put(
                MediaStore.Images.Media.DISPLAY_NAME,
                "MohsinStudio_${System.currentTimeMillis()}.jpg"
            )

            put(
                MediaStore.Images.Media.MIME_TYPE,
                "image/jpeg"
            )

            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "Pictures/MohsinPhotoStudio"
            )
        }

        val uri = contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        )

        if (uri == null) {

            Toast.makeText(
                this,
                "সংরক্ষণ করা যায়নি",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        contentResolver.openOutputStream(uri)?.use {
            out: OutputStream ->

            bitmap.compress(
                Bitmap.CompressFormat.JPEG,
                95,
                out
            )
        }

        Toast.makeText(
            this,
            "ছবি Pictures/MohsinPhotoStudio-তে সংরক্ষিত হয়েছে",
            Toast.LENGTH_LONG
        ).show()
    }
}
