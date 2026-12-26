package de.simchy.bluesharp

import android.app.Activity
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import kotlin.math.max

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var soundPool: SoundPool? = null
    private var kick = 0
    private var snare = 0
    private var hat = 0
    private var click = 0
    private var playing = false
    private var bpm = 80
    private var beat = 0
    private var subdivision = 0
    private var swing = 58
    private var selectedGroove = 0
    private var selectedLick = 0
    private var volume = 0.8f
    private lateinit var status: TextView
    private lateinit var beatDisplay: TextView
    private lateinit var bpmText: TextView
    private lateinit var lickTitle: TextView
    private lateinit var lickTab: TextView
    private lateinit var lickInfo: TextView
    private lateinit var grooveSpinner: Spinner
    private lateinit var startButton: Button
    private lateinit var swingText: TextView

    private data class Groove(val name: String, val description: String, val bpm: Int, val pattern: List<String>)
    private data class Lick(val title: String, val feel: String, val tab: String, val tip: String)

    // Original practice grooves, not transcriptions of commercial recordings.
    private val grooves = listOf(
        Groove("Chicago Shuffle", "Treibender 12/8- bzw. Shuffle-Puls · gut für Turnarounds", 92,
            listOf("KICK", "HAT", "SNARE", "HAT", "KICK", "HAT", "SNARE", "HAT")),
        Groove("Slow Blues", "Viel Platz zwischen den Schlägen · phrasiere hinter dem Beat",  sixty(),
            listOf("KICK", "HAT", "SNARE", "HAT")),
        Groove("Swamp Groove", "Schwerer, gerader Puls mit viel Raum", 76,
            listOf("KICK", "HAT", "HAT", "SNARE")),
        Groove("Boogie Shuffle", "Rollender Shuffle für Achtel- und Triolenübungen", 112,
            listOf("KICK", "HAT", "SNARE", "HAT", "KICK", "HAT", "SNARE", "HAT")),
        Groove("Train Beat", "Gleichmäßiger Zug-Rhythmus für Ausdauer und Timing", 104,
            listOf("KICK", "SNARE", "KICK", "SNARE"))
    )

    private val licks = listOf(
        Lick("1 · Call & Response", "G-Blues · C-Harp · 2. Position",
            "4  -4  5  -4  |  4  -3''  -2",
            "Spiele den ersten Teil als Frage. Lass danach bewusst eine halbe Taktlänge Luft."),
        Lick("2 · Dirty turnaround", "G-Blues · C-Harp · 2. Position",
            "-2  -3''  -2  -1  |  2  -2",
            "Der gebogene Ton auf -3'' soll tief und kontrolliert sein. Nicht hetzen."),
        Lick("3 · Shuffle-Anlauf", "G-Blues · C-Harp · 2. Position",
            "4  -4  5  -5  |  5  -4  4",
            "Übe die Folge erst als Triolen, dann mit Shuffle-Feel."),
        Lick("4 · Slow blues answer", "G-Blues · C-Harp · 2. Position",
            "-2  -2  -3''  -2  |  4  -4",
            "Lange Töne mit Vibrato aus dem Zwerchfell. Lass das Ende ausklingen."),
        Lick("5 · Turnaround idea", "G-Blues · C-Harp · 2. Position",
            "4  -4  5  -5  |  -4  4  -3''  -2",
            "Achte auf saubere Artikulation und setze den letzten Ton als Auftakt.")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createSounds()
        buildUi()
        showLick()
        updateBpm()
    }

    private fun sixty() =  sixtyValue()
    private fun sixtyValue() = 60

    private fun createSounds() {
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .build()
        kick = soundPool!!.load(this, R.raw.kick, 1)
        snare = soundPool!!.load(this, R.raw.snare, 1)
        hat = soundPool!!.load(this, R.raw.hat, 1)
        click = soundPool!!.load(this, R.raw.click, 1)
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 28)
            setBackgroundColor(Color.rgb(23, 20, 17))
        }
        scroll.addView(column)
        setContentView(scroll)

        column.addView(text("SIMCHY", 14, "#D69A42", true))
        column.addView(text("BLUES HARP COACH", 27, "#FFF2DE", true))
        column.addView(text("Metronom · Grooves · Mundharmonika-Licktrainer", 14, "#C6B9A6", false))
        column.addView(space(18))

        val grooveLabel = text("BLUES-GROOVE", 16, "#D69A42", true)
        column.addView(grooveLabel)
        grooveSpinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, grooves.map { it.name })
        grooveSpinner.adapter = adapter
        grooveSpinner.setSelection(0)
        grooveSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedGroove = position
                bpm = grooves[position].bpm
                if (::bpmSeek.isInitialized) bpmSeek.progress = bpm - 40
                if (::bpmText.isInitialized) updateBpm()
                if (::status.isInitialized) status.text = grooves[position].description
                beat = 0
            }
        }
        column.addView(grooveSpinner)
        status = text(grooves[0].description, 13, "#C6B9A6", false)
        column.addView(status)

        column.addView(space(18))
        bpmText = text("80 BPM", 30, "#FFF2DE", true)
        column.addView(bpmText)
        bpmSeek = SeekBar(this).apply {
            max = 200
            progress = bpm - 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) { bpm = p + 40; updateBpm() }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        column.addView(bpmSeek)

        val tap = button("TAP TEMPO") { tapTimes.add(System.currentTimeMillis()); if (tapTimes.size > 4) tapTimes.removeAt(0); if (tapTimes.size >= 2) { val d = tapTimes.zipWithNext { a,b -> b-a }.average(); bpm = (60000.0/d).toInt().coerceIn(40,240); bpmSeek.progress=bpm-40; updateBpm() } }
        column.addView(tap)
        column.addView(space(12))

        beatDisplay = text("1  ·  2  ·  3  ·  4", 24, "#D69A42", true).apply { gravity = Gravity.CENTER }
        column.addView(beatDisplay)
        startButton = button("▶ START") { togglePlay() }
        column.addView(startButton)

        column.addView(space(18))
        column.addView(text("SHUFFLE-FEEL", 16, "#D69A42", true))
        swingText = text("Swing: 58 %", 14, "#FFF2DE", false)
        column.addView(swingText)
        val swingSeek = SeekBar(this).apply {
            max = 40; progress = 18
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { swing = 50+p; swingText.text = "Swing: $swing %" }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        column.addView(swingSeek)
        column.addView(text("50 % = gerade · 66 % = klassischer Shuffle · dazwischen = leichter Swing", 12, "#C6B9A6", false))

        column.addView(space(24))
        column.addView(text("MUNDHARMONIKA-LICKTRAINER", 17, "#D69A42", true))
        lickTitle = text("", 20, "#FFF2DE", true)
        column.addView(lickTitle)
        lickInfo = text("", 13, "#C6B9A6", false)
        column.addView(lickInfo)
        lickTab = text("", 22, "#F3C77B", true).apply {
            setPadding(12, 16, 12, 16)
            background = rounded("#30271F")
        }
        column.addView(lickTab)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        row.addView(button("◀ ZURÜCK") { selectedLick = (selectedLick - 1 + licks.size) % licks.size; showLick() }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(button("NÄCHSTER ▶") { selectedLick = (selectedLick + 1) % licks.size; showLick() }, LinearLayout.LayoutParams(0, -2, 1f))
        column.addView(row)
        val tipTitle = text("ÜBUNGSTIPP", 14, "#D69A42", true)
        column.addView(tipTitle)
        tipView = text("", 14, "#FFF2DE", false)
        column.addView(tipView)

        column.addView(space(18))
        column.addView(text("12-TAKT-BLUES", 16, "#D69A42", true))
        column.addView(text("I  |  I  |  I  |  I\nIV |  IV |  I  |  I\nV  |  IV |  I  |  V", 18, "#FFF2DE", true))
        column.addView(text("Standardform in G: G7 · C7 · D7. C-Harp in 2. Position.", 13, "#C6B9A6", false))
        column.addView(space(20))
        column.addView(text("Tipp: Starte langsam bei 60–80 BPM. Spiele kurze Phrasen, höre auf den Backbeat und steigere das Tempo erst, wenn der Groove locker sitzt.", 13, "#C6B9A6", false))
    }

    private lateinit var bpmSeek: SeekBar
    private lateinit var tipView: TextView
    private val tapTimes = mutableListOf<Long>()

    private fun text(value: String, size: Int, color: String, bold: Boolean): TextView =
        TextView(this).apply {
            text = value; textSize = size.toFloat(); setTextColor(Color.parseColor(color))
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 5, 0, 5)
        }

    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, h) }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label; setTextColor(Color.parseColor("#FFF2DE"))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(92, 54, 29)))
            setOnClickListener { action() }
        }

    private fun button(label: String, action: () -> Unit, params: LinearLayout.LayoutParams): Button =
        button(label, action).also { it.layoutParams = params }

    private fun rounded(color: String) = GradientDrawable().apply {
        setColor(Color.parseColor(color)); cornerRadius = 18f
        setStroke(1, Color.rgb(115, 82, 51))
    }

    private fun updateBpm() { bpmText.text = "$bpm BPM" }

    private fun showLick() {
        val lick = licks[selectedLick]
        lickTitle.text = lick.title
        lickInfo.text = lick.feel
        lickTab.text = lick.tab
        tipView.text = lick.tip
    }

    private fun togglePlay() {
        playing = !playing
        if (playing) {
            startButton.text = "■ STOP"
            beat = 0
            tick()
        } else {
            startButton.text = "▶ START"
            handler.removeCallbacksAndMessages(null)
            beatDisplay.text = "1  ·  2  ·  3  ·  4"
        }
    }

    private fun tick() {
        if (!playing) return
        val pattern = grooves[selectedGroove].pattern
        val symbol = pattern[beat % pattern.size]
        when (symbol) {
            "KICK" -> soundPool?.play(kick, volume, volume, 1, 0, 1f)
            "SNARE" -> soundPool?.play(snare, volume, volume, 1, 0, 1f)
            else -> soundPool?.play(hat, volume * 0.65f, volume * 0.65f, 1, 0, 1f)
        }
        val count = (beat % 4) + 1
        beatDisplay.text = if (count == 1) "1  ·  2  ·  3  ·  4" else "1  ·  2  ·  3  ·  4"
        val beatMs = 60000L / bpm
        val delay = if (grooves[selectedGroove].pattern.size == 8) {
            if (beat % 2 == 0) (beatMs * swing / 100).toLong() else (beatMs * (200 - swing) / 100).toLong()
        } else beatMs
        beat++
        handler.postDelayed({ tick() }, max(80L, delay))
    }

    override fun onDestroy() {
        playing = false
        handler.removeCallbacksAndMessages(null)
        soundPool?.release()
        soundPool = null
        super.onDestroy()
    }
}
