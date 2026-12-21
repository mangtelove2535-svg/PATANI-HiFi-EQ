package com.patani.hifieq
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var virt: Virtualizer? = null
    private var loud: LoudnessEnhancer? = null
    private val sliders = mutableListOf<SeekBar>()
    private lateinit var status: TextView
    private val gold = Color.parseColor("#D4AF37")
    private val panel = Color.parseColor("#17171E")
    private val textCol = Color.parseColor("#F2EAD0")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this); scroll.setBackgroundColor(Color.parseColor("#0B0B0F"))
        val root = LinearLayout(this); root.orientation = LinearLayout.VERTICAL; root.setPadding(36,42,36,42)
        scroll.addView(root)

        root.addView(label("PATANI", 15f, gold, true))
        root.addView(label("Hi-Fi EQ", 38f, textCol, true))
        root.addView(label("GLOBAL EQUALIZER  •  SESSION 0", 12f, Color.GRAY, false))
        status = label("กำลังเปิดระบบเสียง...", 14f, gold, false); root.addView(space(18)); root.addView(status)

        val power = Switch(this); power.text = "  POWER"; power.isChecked = true
        power.setTextColor(textCol); power.textSize = 18f; power.setPadding(24,24,24,24); power.setBackgroundColor(panel)
        root.addView(space(18)); root.addView(power)

        try {
            eq = Equalizer(0, 0); bass = BassBoost(0, 0); virt = Virtualizer(0, 0); loud = LoudnessEnhancer(0)
            eq?.enabled = true; bass?.enabled = true; virt?.enabled = true; loud?.enabled = true
            status.text = "● พร้อมใช้งาน • ${eq?.numberOfBands ?: 0} แบนด์จากเครื่องนี้"
        } catch (e: Exception) { status.text = "เครื่องจำกัด Global EQ: ${e.message}" }

        root.addView(space(22)); root.addView(label("PRESET", 13f, gold, true))
        val presets = LinearLayout(this); presets.orientation = LinearLayout.HORIZONTAL
        listOf("Flat" to 0, "Bass" to 1, "Vocal" to 2, "Hi-Fi" to 3).forEach { (name, mode) ->
            val b = Button(this); b.text = name; b.setTextColor(Color.BLACK); b.setBackgroundColor(gold)
            b.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply{ setMargins(4,8,4,8) }
            b.setOnClickListener { applyPreset(mode) }; presets.addView(b)
        }
        root.addView(presets)

        root.addView(space(18)); root.addView(label("EQUALIZER", 13f, gold, true))
        val e = eq
        if (e != null) {
            val range = e.bandLevelRange; val min = range[0].toInt(); val max = range[1].toInt()
            for (i in 0 until e.numberOfBands) {
                val hz = e.getCenterFreq(i.toShort()) / 1000
                val freq = if (hz >= 1000) "${hz/1000}k Hz" else "$hz Hz"
                val row = LinearLayout(this); row.orientation = LinearLayout.VERTICAL
                row.setPadding(20,14,20,14); row.setBackgroundColor(panel)
                val title = label(freq, 15f, textCol, true); row.addView(title)
                val sb = SeekBar(this); sb.max = max - min; sb.progress = (e.getBandLevel(i.toShort()).toInt() - min)
                sb.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean){
                        val v = p + min; try{ e.setBandLevel(i.toShort(), v.toShort()) }catch(_:Exception){}
                        title.text = "$freq    ${String.format("%+.1f", v/100f)} dB"
                    }
                    override fun onStartTrackingTouch(s: SeekBar?){}
                    override fun onStopTrackingTouch(s: SeekBar?){}
                })
                sliders.add(sb); row.addView(sb); root.addView(space(10)); root.addView(row)
            }
        }

        root.addView(space(22)); root.addView(label("HI-FI EFFECTS", 13f, gold, true))
        root.addView(effectSlider("Bass Boost", 500) { v -> try{ bass?.setStrength(v.toShort()) }catch(_:Exception){} })
        root.addView(effectSlider("Virtualizer / Surround", 500) { v -> try{ virt?.setStrength(v.toShort()) }catch(_:Exception){} })
        root.addView(effectSlider("Loudness", 300) { v -> try{ loud?.setTargetGain(v) }catch(_:Exception){} })

        power.setOnCheckedChangeListener { _, on ->
            eq?.enabled = on; bass?.enabled = on; virt?.enabled = on; loud?.enabled = on
            status.text = if(on) "● เปิดอยู่ • ปรับเสียง global" else "○ ปิดอยู่"
        }
        root.addView(space(24))
        root.addView(label("หมายเหตุ: บางแอป/บางเครื่อง Android อาจไม่ยอมให้ปรับเสียง global ด้วย session 0 เสียงจึงอาจเปลี่ยนเฉพาะบางแอป", 12f, Color.GRAY, false))
        setContentView(scroll)
    }
    private fun applyPreset(mode:Int){
        val e=eq ?: return; val n=e.numberOfBands
        for(i in 0 until n){
            val pos = if(n.toInt()==1) 0.5 else i.toDouble()/(n-1)
            val db = when(mode){ 1-> (1-pos)*7-1; 2-> if(pos in 0.3..0.7) 4.0 else -1.0; 3-> kotlin.math.abs(pos-0.5)*10-1; else->0.0 }
            val v=(db*100).roundToInt().coerceIn(e.bandLevelRange[0].toInt(), e.bandLevelRange[1].toInt())
            try{e.setBandLevel(i.toShort(), v.toShort())}catch(_:Exception){}
            if(i<sliders.size) sliders[i].progress = v - e.bandLevelRange[0].toInt()
        }
        status.text="● ใช้ Preset แล้ว"
    }
    private fun effectSlider(name:String, def:Int, fn:(Int)->Unit): LinearLayout{
        val row=LinearLayout(this); row.orientation=LinearLayout.VERTICAL; row.setPadding(20,14,20,14); row.setBackgroundColor(panel)
        row.addView(label(name,15f,textCol,true)); val sb=SeekBar(this); sb.max=1000; sb.progress=def; fn(def)
        sb.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){fn(p)}
            override fun onStartTrackingTouch(s:SeekBar?){}; override fun onStopTrackingTouch(s:SeekBar?){}
        }); row.addView(sb)
        val wrap=LinearLayout(this); wrap.orientation=LinearLayout.VERTICAL; wrap.addView(space(10)); wrap.addView(row); return wrap
    }
    private fun label(t:String,size:Float,color:Int,bold:Boolean)=TextView(this).apply{
        text=t; textSize=size; setTextColor(color); if(bold) setTypeface(typeface,Typeface.BOLD); gravity=Gravity.START
    }
    private fun space(h:Int)=Space(this).apply{layoutParams=LinearLayout.LayoutParams(1,h)}
    override fun onDestroy(){ eq?.release(); bass?.release(); virt?.release(); loud?.release(); super.onDestroy() }
}
