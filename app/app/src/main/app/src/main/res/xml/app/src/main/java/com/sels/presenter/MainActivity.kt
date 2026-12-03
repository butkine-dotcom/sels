package com.sels.presenter

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private data class Theme(
        val id: String,
        val name: String,
        val bg: String,
        val panel: String,
        val accent: String,
        val textColor: String,
        val frame: String,
        val frameText: String
    )

    private val themes = listOf(
        Theme("night", "Ночь", "#0F172A", "#16233B", "#4ADE80", "#CBD5E1", "#1E3A8A", "#BFDBFE"),
        Theme("gold", "Золото", "#141210", "#211B14", "#D4AF37", "#D9C9A3", "#6B5318", "#F3E3AF"),
        Theme("white", "Светлая", "#FFFFFF", "#EEF2F6", "#0F766E", "#475569", "#0F766E", "#FFFFFF"),
        Theme("brick", "Кирпич", "#1B1412", "#2A1C16", "#F97316", "#E3C9BE", "#7C2D12", "#FED7AA")
    )

    private val PHONE = "СЕЛС 89582719592"
    private val DESC_MAX = 220
    private val DESC_PER_LINE = 44

    // Максимум доп. фото внизу (3 в ряд)
    private val MAX_OTHERS = 3

    private val photos = mutableListOf<Uri>()
    private var mainIndex = 0
    private var themeIndex = 0

    private var photosRow: LinearLayout? = null
    private var themeRow: LinearLayout? = null
    private var historyBox: LinearLayout? = null
    private var descCounter: TextView? = null

    private lateinit var fName: EditText
    private lateinit var fAddr: EditText
    private lateinit var fPrice: EditText
    private lateinit var fArea: EditText
    private lateinit var fType: EditText
    private lateinit var fDesc: EditText

    private val dir: File by lazy {
        val d = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "cards")
        d.mkdirs()
        d
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(24))
        col.setBackgroundColor(Color.parseColor("#F4F5F7"))
        root.addView(col)

        val title = TextView(this)
        title.text = "СЕЛС · презентация объекта"
        title.setTextColor(Color.parseColor("#0F172A"))
        title.textSize = 20f
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        title.setPadding(0, 0, 0, dp(8))
        col.addView(title)

        col.addView(label("Название объекта"))
        fName = field("Например: Теплый склад Чехов")
        col.addView(fName)

        col.addView(label("Адрес"))
        fAddr = field("Московская обл., Чехов, ул. Ильича, 38А")
        col.addView(fAddr)

        col.addView(label("Цена, руб"))
        fPrice = field("17 000 000")
        fPrice.inputType = InputType.TYPE_CLASS_NUMBER
        col.addView(fPrice)

        col.addView(label("Площадь и тип"))
        fArea = field("420 м2 · склад с арендатором")
        col.addView(fArea)

        col.addView(label("Дополнительно"))
        fType = field("ЦА, свободное назначение, 2021 год")
        col.addView(fType)

        col.addView(label("Описание — не больше $DESC_MAX символов"))
        fDesc = field("Готовый арендный бизнес.")
        fDesc.minLines = 4
        fDesc.gravity = Gravity.TOP
        col.addView(fDesc)

        val counter = TextView(this)
        counter.setTextColor(Color.parseColor("#6B7280"))
        counter.textSize = 12f
        counter.setPadding(0, dp(4), 0, dp(4))
        col.addView(counter)
        descCounter = counter

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val len = s?.length ?: 0
                updateCounter(len)
                if (len > DESC_MAX) s?.delete(DESC_MAX, len)
            }
        }
        fDesc.addTextChangedListener(watcher)
        updateCounter(0)

        col.addView(label("Оформление (4 схемы)"))
        val th = LinearLayout(this)
        th.orientation = LinearLayout.HORIZONTAL
        col.addView(th)
        themeRow = th

        col.addView(label("Фото, до 10. Тап — сделать главным, долгое нажатие — удалить"))
        val hs = HorizontalScrollView(this)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        hs.addView(row)
        col.addView(hs)
        photosRow = row

        val addBtn = Button(this)
        addBtn.text = "+ Добавить фото (можно сразу несколько)"
        col.addView(addBtn)
        addBtn.setOnClickListener { pickPhotos() }

        val makeBtn = Button(this)
        makeBtn.text = "Собрать презентацию"
        makeBtn.setBackgroundColor(Color.parseColor("#1F2A44"))
        makeBtn.setTextColor(Color.WHITE)
        col.addView(makeBtn)
        makeBtn.setOnClickListener { buildCard() }

        val hdr = TextView(this)
        hdr.text = "Мои презентации"
        hdr.setTextColor(Color.parseColor("#0F172A"))
        hdr.textSize = 16f
        hdr.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        hdr.setPadding(0, dp(24), 0, dp(8))
        col.addView(hdr)

        val hb = LinearLayout(this)
        hb.orientation = LinearLayout.VERTICAL
        col.addView(hb)
        historyBox = hb

        setContentView(root)
        refreshThemes()
        refreshPhotos()
        refreshHistory()
    }

    private fun updateCounter(len: Int) {
        val c = descCounter ?: return
        val lines = if (len == 0) 0 else (len + DESC_PER_LINE - 1) / DESC_PER_LINE
        c.text = "Введено $len из $DESC_MAX. Свободно ${maxOf(0, DESC_MAX - len)}. Строк в карточке: $lines."
        c.setTextColor(Color.parseColor(if (len > DESC_MAX * 9 / 10) "#B45309" else "#6B7280"))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.setTextColor(Color.parseColor("#6B7280"))
        tv.textSize = 12f
        tv.setPadding(0, dp(10), 0, dp(4))
        return tv
    }

    private fun field(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setTextColor(Color.parseColor("#111827"))
        e.setBackgroundColor(Color.WHITE)
        e.setPadding(dp(12), dp(10), dp(12), dp(10))
        return e
    }

    private fun refreshThemes() {
        val row = themeRow ?: return
        row.removeAllViews()
        for (i in themes.indices) {
            val t = themes[i]
            val holder = LinearLayout(this)
            holder.orientation = LinearLayout.VERTICAL
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.rightMargin = dp(6)
            holder.layoutParams = lp

            val b = Button(this)
            b.text = if (i == themeIndex) "ВЫБРАНО" else "."
            b.textSize = 10f
            b.setBackgroundColor(Color.parseColor(t.accent))
            b.setTextColor(Color.parseColor(if (t.id == "white") "#0F766E" else "#FFFFFF"))
            b.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50))
            b.setOnClickListener {
                themeIndex = i
                refreshThemes()
                Toast.makeText(this, "Схема: " + t.name, Toast.LENGTH_SHORT).show()
            }
            holder.addView(b)

            val cap = TextView(this)
            cap.text = t.name
            cap.textSize = 11f
            cap.gravity = Gravity.CENTER
            cap.setTextColor(Color.parseColor(if (i == themeIndex) "#0F172A" else "#9CA3AF"))
            holder.addView(cap)
            row.addView(holder)
        }
    }

    private fun pickPhotos() {
        if (photos.size >= 10) {
            Toast.makeText(this, "Максимум 10 фото", Toast.LENGTH_SHORT).show()
            return
        }
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "image/*"
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        startActivityForResult(Intent.createChooser(i, "Выберите фото"), 100)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 100 || resultCode != RESULT_OK || data == null) return
        val clip = data.clipData
        if (clip != null) {
            var k = 0
            while (k < clip.itemCount) {
                if (photos.size < 10) {
                    val it = clip.getItemAt(k)
                    if (it != null) photos.add(it.uri)
                }
                k++
            }
        } else {
            val u = data.data
            if (u != null && photos.size < 10) photos.add(u)
        }
        refreshPhotos()
    }

    private fun refreshPhotos() {
        val row = photosRow ?: return
        row.removeAllViews()
        if (mainIndex >= photos.size) mainIndex = 0
        var k = 0
        while (k < photos.size) {
            val index = k
            val holder = LinearLayout(this)
            holder.orientation = LinearLayout.VERTICAL
            val lp = LinearLayout.LayoutParams(dp(100), LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.rightMargin = dp(8)
            holder.layoutParams = lp

            val iv = ImageView(this)
            iv.layoutParams = LinearLayout.LayoutParams(dp(100), dp(100))
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageURI(photos[index])
            if (index == mainIndex) {
                iv.setPadding(dp(4), dp(4), dp(4), dp(4))
                iv.setBackgroundColor(Color.parseColor("#0F766E"))
            }
            iv.setOnClickListener {
                mainIndex = index
                refreshPhotos()
            }
            iv.setOnLongClickListener {
                photos.removeAt(index)
                if (mainIndex >= photos.size) mainIndex = 0
                refreshPhotos()
                true
            }
            holder.addView(iv)

            val cap = TextView(this)
            cap.text = if (index == mainIndex) "главное" else (index + 1).toString()
            cap.textSize = 10f
            cap.gravity = Gravity.CENTER
            cap.setTextColor(Color.parseColor(if (index == mainIndex) "#0F766E" else "#6B7280"))
            holder.addView(cap)
            row.addView(holder)
            k++
        }
        if (photos.isEmpty()) {
            val tv = TextView(this)
            tv.text = "Фото не добавлены"
            tv.setTextColor(Color.parseColor("#9CA3AF"))
            row.addView(tv)
        }
    }

    private fun decode(uri: Uri): Bitmap? {
        try {
            val input = contentResolver.openInputStream(uri) ?: return null
            val opts = BitmapFactory.Options()
            opts.inSampleSize = 2
            val b = BitmapFactory.decodeStream(input, null, opts)
            input.close()
            return b
        } catch (e: Exception) {
            return null
        }
    }

    private fun buildCard() {
        val name = if (fName.text.toString().isBlank()) "Объект недвижимости" else fName.text.toString()
        val addr = fAddr.text.toString()
        val price = fPrice.text.toString()
        val area = fArea.text.toString()
        val extra = fType.text.toString()
        val desc = fDesc.text.toString()

        val bmp = renderCard(name, addr, price, area, extra, desc, themes[themeIndex])
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fname = "sels_" + themes[themeIndex].id + "_" + stamp + ".png"
        val file = File(dir, fname)
        try {
            val out = FileOutputStream(file)
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.close()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось сохранить: " + e.message, Toast.LENGTH_LONG).show()
            return
        }
        val saved = saveToDownloads(file)
        refreshHistory()
        Toast.makeText(
            this,
            if (saved) "Сохранено в Загрузки/SELS" else "Сохранено внутри приложения",
            Toast.LENGTH_LONG
        ).show()
        shareFile(file)
    }

    private fun saveToDownloads(file: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues()
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                values.put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SELS")
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                val out = contentResolver.openOutputStream(uri) ?: return false
                out.write(file.readBytes())
                out.close()
                true
            } else {
                val target = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    file.name
                )
                target.writeBytes(file.readBytes())
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun refreshHistory() {
        val box = historyBox ?: return
        box.removeAllViews()
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".png") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            val tv = TextView(this)
            tv.text = "Пока пусто. Собранные карточки появятся здесь и в Загрузки/SELS."
            tv.setTextColor(Color.parseColor("#6B7280"))
            tv.textSize = 13f
            box.addView(tv)
            return
        }
        var shown = 0
        for (f in files) {
            if (shown >= 20) break
            shown++
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, dp(6), 0, dp(6))
            row.setBackgroundColor(Color.WHITE)

            val iv = ImageView(this)
            val lp = LinearLayout.LayoutParams(dp(64), dp(64))
            lp.rightMargin = dp(10)
            iv.layoutParams = lp
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            val opts = BitmapFactory.Options()
            opts.inSampleSize = 8
            iv.setImageBitmap(BitmapFactory.decodeFile(f.absolutePath, opts))
            row.addView(iv)

            val info = TextView(this)
            val d = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(Date(f.lastModified()))
            info.text = f.name.replace("sels_", "").replace(".png", "") + "\n" + d
            info.setTextColor(Color.parseColor("#111827"))
            info.textSize = 12f
            info.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(info)

            val open = Button(this)
            open.text = "Открыть"
            open.setOnClickListener { openFile(f) }
            row.addView(open)

            val send = Button(this)
            send.text = "Отпр."
            send.setOnClickListener { shareFile(f) }
            row.addView(send)

            box.addView(row)
        }
    }

    private fun fileUri(f: File): Uri =
        androidx.core.content.FileProvider.getUriForFile(this, packageName + ".files", f)

    private fun openFile(f: File) {
        try {
            val uri = fileUri(f)
            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(uri, "image/png")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Открыть не удалось, отправляю...", Toast.LENGTH_SHORT).show()
            shareFile(f)
        }
    }

    private fun shareFile(f: File) {
        try {
            val uri = fileUri(f)
            val share = Intent(Intent.ACTION_SEND)
            share.type = "image/png"
            share.putExtra(Intent.EXTRA_STREAM, uri)
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(share, "Отправить презентацию"))
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось отправить: " + e.message, Toast.LENGTH_LONG).show()
        }
    }

    private data class CardParts(
        val others: MutableList<Uri>,
        val lines: MutableList<String>,
        val lineH: Float
    )

    private fun measureCard(name: String, addr: String, extra: String, desc: String): CardParts {
        val others = mutableListOf<Uri>()
        var i = 0
        // берём до MAX_OTHERS (3) фото, кроме главного
        while (i < photos.size && others.size < MAX_OTHERS) {
            if (i != mainIndex) others.add(photos[i])
            i++
        }
        val lines = mutableListOf<String>()
        if (extra.isNotBlank()) for (l in wrap(extra, 40)) lines.add(l)
        for (l in wrap(desc, 40)) lines.add(l)
        return CardParts(others, lines, 44f)
    }

    private fun renderCard(
        name: String, addr: String, price: String,
        area: String, extra: String, desc: String, t: Theme
    ): Bitmap {
        val w = 1080
        val fw = 34f
        val inner = fw + 26f
        val heroBottom = 700f
        val parts = measureCard(name, addr, extra, desc)

        // --- размеры фото-плиток: 3 в ряд ---
        val gap = 24f
        val tilesW = w - 2 * inner - 2 * gap - 48f  // доступная ширина под 3 плитки
        val mw = tilesW / 3f                         // ширина одной плитки
        val mh = mw * 0.72f                          // пропорция плитки

        val photosTop = heroBottom + 250f + parts.lines.size * parts.lineH + 40f
        val h = (photosTop + mh + fw + 40f).toInt()

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor(t.bg))

        val heroTop = fw
        var hero: Bitmap? = null
        if (photos.size > 0) {
            val safe = if (mainIndex < photos.size) mainIndex else 0
            hero = decode(photos[safe])
        }
        if (hero != null) {
            val dst = RectF(0f, heroTop, w.toFloat(), heroBottom)
            c.drawBitmap(hero, Rect(0, 0, hero.width, hero.height), dst, Paint(Paint.FILTER_BITMAP_FLAG))
            val ov = Paint()
            ov.color = Color.parseColor("#99000000")
            c.drawRect(RectF(0f, 280f, w.toFloat(), heroBottom), ov)
        } else {
            val g = LinearGradient(
                0f, heroTop, w.toFloat(), heroBottom,
                Color.parseColor(t.frame), Color.parseColor(t.bg), Shader.TileMode.CLAMP
            )
            val p = Paint()
            p.shader = g
            c.drawRect(RectF(0f, heroTop, w.toFloat(), heroBottom), p)
        }

        val tw = Paint(Paint.ANTI_ALIAS_FLAG)
        tw.color = Color.WHITE
        tw.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        tw.textSize = 58f
        var y = 360f
        for (line in wrap(shortName(name), 24)) {
            c.drawText(line, inner + 20f, y, tw)
            y += 64f
        }
        tw.typeface = Typeface.DEFAULT
        tw.textSize = 28f
        tw.color = Color.parseColor("#E2E8F0")
        y += 4f
        for (line in wrap(addr, 46)) {
            if (y > heroBottom - 40f) break
            c.drawText(line, inner + 20f, y, tw)
            y += 38f
        }

        val panel = Paint()
        panel.color = Color.parseColor(t.panel)
        c.drawRoundRect(
            RectF(inner + 20f, heroBottom + 26f, w - inner - 20f, heroBottom + 210f),
            28f, 28f, panel
        )

        val pw = Paint(Paint.ANTI_ALIAS_FLAG)
        pw.color = Color.parseColor(t.accent)
        pw.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val priceText = if (price.isBlank()) "Цена по запросу" else grouped(price) + " руб"
        var size = 62f
        pw.textSize = size
        val maxW = w - 2 * inner - 80f
        while (pw.measureText(priceText) > maxW && size > 28f) {
            size -= 4f
            pw.textSize = size
        }
        c.drawText(priceText, inner + 50f, heroBottom + 96f, pw)

        val sec = Paint(Paint.ANTI_ALIAS_FLAG)
        sec.color = Color.parseColor(t.textColor)
        sec.textSize = 30f
        c.drawText(area, inner + 50f, heroBottom + 158f, sec)

        // ---- описание по центру блока ----
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = Color.parseColor(t.textColor)
        body.textSize = 32f
        body.textAlign = Paint.Align.CENTER
        val textLeft = inner + 30f
        val textRight = w - inner - 30f
        val textCenter = (textLeft + textRight) / 2f
        val lines = parts.lines
        val lineH = parts.lineH
        val textTop = heroBottom + 250f
        var ty = textTop + 30f
        for (l in lines) {
            c.drawText(l, textCenter, ty, body)
            ty += lineH
        }

        // ---- 3 фото в ряд под описанием ----
        val others = parts.others
        val blockTop = ty - lineH + 40f
        if (others.isNotEmpty()) {
            val bd = Paint(Paint.ANTI_ALIAS_FLAG)
            bd.style = Paint.Style.STROKE
            bd.strokeWidth = 5f
            bd.color = Color.parseColor(t.frameText)

            fun drawSlot(u: Uri, rx: Float, ry: Float) {
                val b = decode(u)
                if (b != null) {
                    c.drawBitmap(
                        b,
                        Rect(0, 0, b.width, b.height),
                        RectF(rx, ry, rx + mw, ry + mh),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                } else {
                    val p2 = Paint()
                    p2.color = Color.parseColor(t.panel)
                    c.drawRect(RectF(rx, ry, rx + mw, ry + mh), p2)
                }
                c.drawRect(RectF(rx, ry, rx + mw, ry + mh), bd)
            }

            val startX = inner + 24f
            if (others.size > 0) drawSlot(others[0], startX, blockTop)
            if (others.size > 1) drawSlot(others[1], startX + mw + gap, blockTop)
            if (others.size > 2) drawSlot(others[2], startX + 2 * (mw + gap), blockTop)
        }

        drawFrame(c, w, h, fw, t)
        return bmp
    }

    private fun drawFrame(c: Canvas, w: Int, h: Int, fw: Float, t: Theme) {
        val p = Paint()
        p.color = Color.parseColor(t.frame)
        c.drawRect(RectF(0f, 0f, w.toFloat(), fw), p)
        c.drawRect(RectF(0f, h - fw, w.toFloat(), h.toFloat()), p)
        c.drawRect(RectF(0f, 0f, fw, h.toFloat()), p)
        c.drawRect(RectF(w - fw, 0f, w.toFloat(), h.toFloat()), p)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG)
        tp.color = Color.parseColor(t.frameText)
        tp.textSize = 19f
        tp.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val label = PHONE + "  ·  "

        val stepH = tp.measureText(label)
        var x = 0f
        var guard = 0
        while (x < w) {
            c.drawText(label, x, fw - 11f, tp)
            x += stepH
            guard++
            if (guard > 200) break
        }
        x = -stepH / 2
        while (x < w) {
            c.drawText(label, x, h - 11f, tp)
            x += stepH
        }

        val tw2 = Paint(Paint.ANTI_ALIAS_FLAG)
        tw2.color = Color.parseColor(t.frameText)
        tw2.textSize = 19f
        tw2.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val vStep = tw2.measureText(label)

        var vy = fw + 6f
        while (vy < h - fw) {
            c.save()
            c.rotate(-90f, fw / 2f, vy)
            c.drawText(label, fw / 2f - tw2.measureText(label) / 2f, vy + 7f, tw2)
            c.restore()
            vy += vStep
        }
        vy = fw + 6f
        val cx = w - fw / 2f
        while (vy < h - fw) {
            c.save()
            c.rotate(90f, cx, vy)
            c.drawText(label, cx - tw2.measureText(label) / 2f, vy + 7f, tw2)
            c.restore()
            vy += vStep
        }
    }

    private fun shortName(name: String): String {
        val n = name.trim()
        return if (n.length > 60) n.substring(0, 60) else n
    }

    private fun grouped(num: String): String {
        val digits = num.filter { it.isDigit() }
        if (digits.isEmpty()) return num
        val sb = StringBuilder()
        var cnt = 0
        var k = digits.length - 1
        while (k >= 0) {
            sb.append(digits[k])
            cnt++
            if (cnt % 3 == 0 && k > 0) sb.append(' ')
            k--
        }
        return sb.reverse().toString()
    }

    private fun wrap(text: String, maxChars: Int): List<String> {
        if (text.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            var line = StringBuilder()
            for (word in paragraph.split(" ")) {
                if (word.isBlank()) continue
                if (line.length + word.length + 1 > maxChars && line.isNotEmpty()) {
                    out.add(line.toString())
                    line = StringBuilder()
                }
                if (line.isNotEmpty()) line.append(' ')
                line.append(word)
            }
            if (line.isNotEmpty()) out.add(line.toString())
        }
        return out
    }
}
