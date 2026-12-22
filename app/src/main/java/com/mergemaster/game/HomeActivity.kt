package com.mergemaster.game

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mergemaster.game.sound.SoundManager
import com.mergemaster.game.theme.ThemeFilterDialog
import com.mergemaster.game.theme.ThemeManager
import android.view.WindowManager
class HomeActivity : AppCompatActivity() {

    private lateinit var tvGridLabel: TextView
    private lateinit var btnPlay: Button
    private lateinit var btnContinue: Button
    private lateinit var btnNewGame: Button
    private lateinit var btnLeft: View
    private lateinit var btnRight: View
    private lateinit var previewBoard: GameBoardView
    private lateinit var continueGroup: LinearLayout
    private lateinit var btnHelp: View
    private lateinit var btnSettings: View

    private lateinit var sound: SoundManager

    private val gridSizes = intArrayOf(4, 5, 6, 8)
    private val gridNames = arrayOf("Classic - 4x4", "Large - 5x5", "Wide - 6x6", "Epic - 8x8")
    private var sizeIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        sound = SoundManager(this)
        ThemeManager.set(PrefsManager.getTheme(this))
        bindViews()
        sizeIndex = gridSizes.indexOfFirst { it == PrefsManager.getGridSize(this) }.let { if (it < 0) 1 else it }
        updateAll()
        setListeners()
    }

    override fun onResume() {
        super.onResume()
        sound.resumeBg()
        updateAll()
        hideSystemUI()
    }

    override fun onPause()   { super.onPause();   sound.pauseBg() }
    override fun onDestroy() { super.onDestroy(); sound.release() }

    private fun bindViews() {
        tvGridLabel     = findViewById(R.id.tv_grid_label)
        btnPlay         = findViewById(R.id.btn_play)
        btnContinue     = findViewById(R.id.btn_continue)
        btnNewGame      = findViewById(R.id.btn_new_game)
        btnLeft         = findViewById(R.id.btn_grid_left)
        btnRight        = findViewById(R.id.btn_grid_right)
        previewBoard    = findViewById(R.id.preview_board)
        continueGroup   = findViewById(R.id.continue_group)
        btnHelp         = findViewById(R.id.btn_help)
        btnSettings     = findViewById(R.id.btn_settings_icon)
        val btnFilter: View = findViewById(R.id.btn_filter_icon)
        btnFilter.setOnClickListener { sound.playTap(); animBtn(it); showFilter() }
    }

    private fun updateAll() {
        updateGridLabel()
        updatePreview()
        updateButtons()
    }

    private fun updateGridLabel() {
        tvGridLabel.text = gridNames[sizeIndex]
        PrefsManager.saveGridSize(this, gridSizes[sizeIndex])
    }

    private fun updatePreview() {
        val gs = gridSizes[sizeIndex]
        val eng = GameEngine(gs)
        val s4  = listOf(512,32,8,4, 64,16,4,2, 4,8,2,0, 2,0,0,0)
        val s5  = listOf(128,64,32,16,8, 32,16,8,4,2, 8,4,2,0,0, 2,0,0,0,0, 0,0,0,0,0)
        val s6  = listOf(256,128,64,32,16,8, 64,32,16,8,4,2, 16,8,4,2,0,0, 4,2,0,0,0,0, 2,0,0,0,0,0, 0,0,0,0,0,0)
        val s8  = listOf(2048,1024,512,256,128,64,32,16,
            512,256,128,64,32,16,8,4,
            256,128,64,32,16,8,4,2,
            128,64,32,16,8,4,2,0,
            64,32,16,8,4,2,0,0,
            32,16,8,4,2,0,0,0,
            16,8,4,2,0,0,0,0,
            4,2,0,0,0,0,0,0)
        val pool = when(gs) { 4->s4; 5->s5; 6->s6; else->s8 }
        var i = 0
        for (r in 0 until gs) for (c in 0 until gs) {
            eng.grid[r][c] = if (i < pool.size) pool[i] else 0; i++
        }
        previewBoard.setEngine(eng)
    }

    private fun updateButtons() {
        val currentSize = gridSizes[sizeIndex]
        val hasSave = SaveManager.hasSave(this, currentSize)
        if (hasSave) {
            btnPlay.visibility = View.GONE
            continueGroup.visibility = View.VISIBLE
        } else {
            btnPlay.visibility = View.VISIBLE
            continueGroup.visibility = View.GONE
        }
    }

    private fun setListeners() {
        btnLeft.setOnClickListener  { sound.playTap(); animBtn(it); sizeIndex=(sizeIndex-1+gridSizes.size)%gridSizes.size; updateAll() }
        btnRight.setOnClickListener { sound.playTap(); animBtn(it); sizeIndex=(sizeIndex+1)%gridSizes.size; updateAll() }
        btnPlay.setOnClickListener      { sound.playTap(); animBtn(it); launchGame(false) }
        btnContinue.setOnClickListener  { sound.playTap(); animBtn(it); launchGame(false) }
        btnNewGame.setOnClickListener   { sound.playTap(); animBtn(it); confirmNewGame() }
        btnHelp.setOnClickListener      { sound.playTap(); showHelp() }
        btnSettings.setOnClickListener  { sound.playTap(); showSettings() }
    }

    private fun confirmNewGame() {
        AlertDialog.Builder(this, R.style.SketchDialog)
            .setTitle("New Game?")
            .setMessage("Your current progress for ${gridNames[sizeIndex]} will be lost.")
            .setPositiveButton("Start Fresh") { _,_ ->
                SaveManager.clear(this, gridSizes[sizeIndex])
                updateButtons()
                launchGame(true)
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun launchGame(forceNew: Boolean) {
        startActivity(Intent(this, GameActivity::class.java)
            .putExtra("force_new", forceNew)
            .putExtra("grid_size", gridSizes[sizeIndex]))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun animBtn(v: View) {
        v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(70)
            .withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(120)
                .setInterpolator(OvershootInterpolator(2f)).start() }.start()
    }

    private fun showHelp() {
        val dlg = android.app.Dialog(this)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        dlg.setContentView(R.layout.dialog_how_to_play)
        dlg.window?.setLayout(
            android.view.WindowManager.LayoutParams.MATCH_PARENT,
            android.view.WindowManager.LayoutParams.MATCH_PARENT)
        val pager: androidx.viewpager2.widget.ViewPager2 = dlg.findViewById(R.id.pager_how_to_play)
        val tvPage: TextView = dlg.findViewById(R.id.tv_page_indicator)
        val btnPrev: View = dlg.findViewById(R.id.btn_prev_page)
        val btnNext: View = dlg.findViewById(R.id.btn_next_page)
        val btnPlay: View = dlg.findViewById(R.id.btn_play_now)
        class HelpAdapter : androidx.recyclerview.widget.RecyclerView.Adapter<androidx.recyclerview.widget.RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int) =
                object : androidx.recyclerview.widget.RecyclerView.ViewHolder(
                    layoutInflater.inflate(R.layout.item_how_to_play, parent, false)) {}
            override fun getItemCount() = 3
            override fun onBindViewHolder(holder: androidx.recyclerview.widget.RecyclerView.ViewHolder, pos: Int) {
                val img: android.widget.ImageView = holder.itemView.findViewById(R.id.img_how_to_play)
                img.setImageResource(when(pos) { 0->R.drawable.how_to_play_1; 1->R.drawable.how_to_play_2; else->R.drawable.how_to_play_3 })
            }
        }
        pager.adapter = HelpAdapter()
        fun updateControls(pos: Int) {
            tvPage.text = "${pos+1} / 3"
            btnPrev.visibility = if(pos==0) View.INVISIBLE else View.VISIBLE
            btnNext.visibility = if(pos==2) View.INVISIBLE else View.VISIBLE
            btnPlay.visibility = if(pos==2) View.VISIBLE else View.GONE
        }
        pager.registerOnPageChangeCallback(object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(pos: Int) { updateControls(pos) }
        })
        updateControls(0)
        btnPrev.setOnClickListener { sound.playTap(); pager.currentItem = pager.currentItem - 1 }
        btnNext.setOnClickListener { sound.playTap(); pager.currentItem = pager.currentItem + 1 }
        btnPlay.setOnClickListener { sound.playTap(); dlg.dismiss() }
        dlg.show()
    }

    private fun showSettings() {
        val dlg = android.app.Dialog(this)
        dlg.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        dlg.setContentView(R.layout.dialog_settings)
        val btnReturn: Button    = dlg.findViewById(R.id.btn_return)
        val btnMusic: View       = dlg.findViewById(R.id.btn_music)
        val btnSound: View       = dlg.findViewById(R.id.btn_sound)
        val tvMusic: TextView    = dlg.findViewById(R.id.tv_music)
        val tvSound: TextView    = dlg.findViewById(R.id.tv_sound)
        val btnHowToPlay: Button = dlg.findViewById(R.id.btn_how_to_play)
        fun updateUI() {
            tvSound.text  = "SOUND\n${if(sound.enabled) "ON" else "OFF"}"
            tvMusic.text  = "MUSIC\n${if(sound.bgMusicEnabled) "ON" else "OFF"}"
            tvSound.alpha = if(sound.enabled) 1f else 0.5f
            tvMusic.alpha = if(sound.bgMusicEnabled) 1f else 0.5f
        }
        updateUI()
        btnReturn.setOnClickListener    { sound.playTap(); dlg.dismiss() }
        btnMusic.setOnClickListener     { sound.playTap(); sound.bgMusicEnabled = !sound.bgMusicEnabled; updateUI() }
        btnSound.setOnClickListener     { sound.enabled = !sound.enabled; sound.playTap(); updateUI() }
        btnHowToPlay.setOnClickListener { sound.playTap(); dlg.dismiss(); showHelp() }
        dlg.show()
    }

    private fun showFilter() {
        ThemeFilterDialog.show(this, sound) {
            updatePreview()
        }
    }
    private fun hideSystemUI() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
    }
}