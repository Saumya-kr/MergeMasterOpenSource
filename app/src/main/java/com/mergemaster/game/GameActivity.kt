package com.mergemaster.game

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mergemaster.game.sound.SoundManager
import com.mergemaster.game.theme.ThemeFilterDialog

class GameActivity : AppCompatActivity() {

    private lateinit var board: GameBoardView
    private lateinit var tvScore: TextView
    private lateinit var tvBest: TextView
    private lateinit var btnUndo: View
    private lateinit var btnShuffle: View
    private lateinit var tvUndoCnt: TextView
    private lateinit var tvShuffleCnt: TextView
    private lateinit var btnBack: ImageButton
    private lateinit var btnRetry: ImageButton
    private lateinit var btnGameSettings: ImageButton
    private lateinit var btnGameFilter: View

    private lateinit var engine: GameEngine
    private lateinit var sound: SoundManager
    private var gridSize = 4
    private var isAnimating = false
    private var shownWin = false
    private val h = Handler(Looper.getMainLooper())

    private val unlockedMilestones   = mutableSetOf<Int>()
    private var sessionBest          = 0
    private var shownNewBestThisGame = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        sound = SoundManager(this)
        gridSize = intent.getIntExtra("grid_size", PrefsManager.getGridSize(this))
        val forceNew = intent.getBooleanExtra("force_new", false)
        engine = GameEngine(gridSize)
        engine.setScores(PrefsManager.getBestScore(this, gridSize))
        if (!forceNew && !SaveManager.load(this, engine)) engine.reset() else if (forceNew) engine.reset()
        sessionBest = engine.bestScore
        bindViews()
        board.setEngine(engine)
        setListeners()
        updateUI()
    }

    override fun onResume() {
        super.onResume()
        sound.resumeBg()
        hideSystemUI()
    }
    override fun onPause() {
        super.onPause()
        sound.pauseBg()
        if (!engine.isGameOver) SaveManager.save(this, engine)
        else SaveManager.clear(this, gridSize)
    }
    override fun onDestroy() {
        super.onDestroy()
        sound.release()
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

    private fun bindViews() {
        board           = findViewById(R.id.game_board)
        tvScore         = findViewById(R.id.tv_score)
        tvBest          = findViewById(R.id.tv_best)
        btnUndo         = findViewById(R.id.btn_undo)
        btnShuffle      = findViewById(R.id.btn_shuffle)
        tvUndoCnt       = findViewById(R.id.tv_undo_cnt)
        tvShuffleCnt    = findViewById(R.id.tv_shuffle_cnt)
        btnBack         = findViewById(R.id.btn_back)
        btnRetry        = findViewById(R.id.btn_retry)
        btnGameSettings = findViewById(R.id.btn_game_settings)
        btnGameFilter   = findViewById(R.id.btn_game_filter)
    }

    private fun setListeners() {
        board.onSwipe = { dir -> if (!isAnimating && !engine.isGameOver) handleMove(dir) }
        btnBack.setOnClickListener         { sound.playTap(); showPause() }
        btnRetry.setOnClickListener        { sound.playTap(); confirmRetry() }
        btnGameSettings.setOnClickListener { sound.playTap(); showGameSettings() }
        btnGameFilter.setOnClickListener   { sound.playTap(); showFilter() }
        btnUndo.setOnClickListener         { sound.playTap(); animBtn(btnUndo);    doUndo() }
        btnShuffle.setOnClickListener      { sound.playTap(); animBtn(btnShuffle); doShuffle() }
    }

    private fun confirmRetry() {
        AlertDialog.Builder(this, R.style.SketchDialog)
            .setTitle("🔄 Retry?")
            .setMessage("Start a brand new ${gridSize}x${gridSize} game?")
            .setPositiveButton("Yes!") { _, _ -> newGame() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showGameSettings() {
        val dlg = android.app.Dialog(this)
        dlg.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        dlg.setContentView(R.layout.dialog_game_settings)
        fun updateLabels() {
            dlg.findViewById<TextView>(R.id.tv_music_state).text =
                if (sound.bgMusicEnabled) "🎵 Music  ON" else "🔇 Music  OFF"
            dlg.findViewById<TextView>(R.id.tv_sound_state).text =
                if (sound.enabled) "🔊 Sound  ON" else "🔕 Sound  OFF"
            dlg.findViewById<View>(R.id.btn_music_toggle).alpha = if (sound.bgMusicEnabled) 1f else 0.55f
            dlg.findViewById<View>(R.id.btn_sound_toggle).alpha = if (sound.enabled) 1f else 0.55f
        }
        updateLabels()
        dlg.findViewById<View>(R.id.btn_music_toggle).setOnClickListener {
            sound.playTap(); sound.bgMusicEnabled = !sound.bgMusicEnabled; updateLabels()
        }
        dlg.findViewById<View>(R.id.btn_sound_toggle).setOnClickListener {
            sound.enabled = !sound.enabled; sound.playTap(); updateLabels()
        }
        dlg.findViewById<View>(R.id.btn_settings_close).setOnClickListener {
            sound.playTap(); dlg.dismiss()
        }
        dlg.show()
        val dm = resources.displayMetrics
        dlg.window?.setLayout((dm.widthPixels * 0.82).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private fun doUndo(): Boolean {
        return if (engine.undoCount > 0) {
            if (engine.undo()) {
                board.setEngine(engine); board.refresh(); updateUI()
                SaveManager.save(this, engine); toast("↩ Undo!"); true
            } else false
        } else {
            toast("No undos left!")
            false
        }
    }

    private fun doShuffle(): Boolean {
        return if (engine.shuffleCount > 0) {
            if (engine.shuffle()) {
                board.setEngine(engine); board.refresh(); updateUI()
                SaveManager.save(this, engine); toast("🔀 Shuffled!"); true
            } else false
        } else {
            toast("No shuffles left!")
            false
        }
    }

    private fun handleMove(dir: Direction) {
        val oldGrid = engine.grid.map { it.clone() }.toTypedArray()
        val result  = engine.move(dir)
        if (!result.boardChanged) return
        sound.playSwipe()
        isAnimating = true
        val moves = TileMovement.compute(oldGrid, engine.grid, dir, gridSize)
        board.animateSlide(moves) {
            updateUI()
            if (result.mergedPositions.isNotEmpty()) {
                board.animateMerge(result.mergedPositions) {
                    result.spawnEvent?.let { board.animateSpawn(it.position) }
                    sound.playMerge()
                    isAnimating = false
                    saveScore()
                    checkCelebrations(result)
                    checkEnd(result)
                }
            } else {
                result.spawnEvent?.let { board.animateSpawn(it.position) }
                isAnimating = false
                saveScore()
                checkEnd(result)
            }
        }
    }

    private fun checkEnd(result: MoveResult) {
        when {
            engine.hasWon && !shownWin -> {
                shownWin = true; h.postDelayed({ showWin() }, 300)
            }
            engine.isGameOver -> {
                SaveManager.clear(this, gridSize)
                h.postDelayed({
                    if (!isFinishing && !isDestroyed) showGameOver()
                }, 300)
            }
        }
    }

    private fun checkCelebrations(result: MoveResult) {
        if (engine.isGameOver) return
        val isNewBest = !shownNewBestThisGame
                && sessionBest > 0
                && engine.score > sessionBest
        val milestoneValues = listOf(256, 512, 1024, 2048, 4096, 8192, 16384)
        val newMilestone = result.mergedPositions
            .mapNotNull { pos ->
                val v = engine.getGridValue(pos.row, pos.col)
                if (v in milestoneValues && v !in unlockedMilestones) v else null
            }.maxOrNull()
        when {
            isNewBest && newMilestone != null -> {
                shownNewBestThisGame = true
                sessionBest = engine.score
                unlockedMilestones.add(newMilestone)
                h.postDelayed({ showNewBest(onDone = { showMilestone(newMilestone) }) }, 350)
            }
            isNewBest -> {
                shownNewBestThisGame = true
                sessionBest = engine.score
                h.postDelayed({ showNewBest(onDone = {}) }, 350)
            }
            newMilestone != null -> {
                unlockedMilestones.add(newMilestone)
                h.postDelayed({ showMilestone(newMilestone) }, 350)
            }
        }
    }

    private fun updateUI() {
        tvScore.text      = "%,d".format(engine.score)
        tvBest.text       = "%,d".format(engine.bestScore)
        tvUndoCnt.text    = engine.undoCount.toString()
        tvShuffleCnt.text = engine.shuffleCount.toString()
        btnUndo.alpha    = if (engine.undoCount > 0) 1f else 0.5f
        btnShuffle.alpha = if (engine.shuffleCount > 0) 1f else 0.5f
    }

    private fun saveScore() {
        val current = PrefsManager.getBestScore(this, gridSize)
        if (engine.bestScore > current)
            PrefsManager.saveBestScore(this, gridSize, engine.bestScore)
    }

    private fun animBtn(v: View) {
        v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(70)
            .withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(100)
                .setInterpolator(OvershootInterpolator(2f)).start() }.start()
    }

    private fun showPause() {
        AlertDialog.Builder(this, R.style.SketchDialog).setTitle("⏸  Game Paused")
            .setPositiveButton("Resume") { d, _ -> d.dismiss() }
            .setNeutralButton("New Game") { _, _ -> newGame() }
            .setNegativeButton("Home") { _, _ -> finish() }
            .setCancelable(false).show()
    }

    private fun showGameOver() {
        PrefsManager.incGamesPlayed(this)
        sound.pauseBg()
        try {
            val dlg = android.app.Dialog(this)
            dlg.window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            dlg.setCancelable(false)
            val root = layoutInflater.inflate(R.layout.dialog_game_over, null)
            dlg.setContentView(root)
            root.findViewById<TextView>(R.id.tv_go_score).text = "%,d".format(engine.score)
            root.findViewById<TextView>(R.id.tv_go_best).text  = "%,d".format(engine.bestScore)

            // UNDO in game over
            root.findViewById<View>(R.id.btn_go_undo).apply {
                alpha = if (engine.undoCount > 0) 1f else 0.5f
                setOnClickListener {
                    sound.playTap()
                    if (doUndo()) { dlg.dismiss(); sound.resumeBg() }
                }
            }
            // SHUFFLE in game over
            root.findViewById<View>(R.id.btn_go_shuffle).apply {
                alpha = if (engine.shuffleCount > 0) 1f else 0.5f
                setOnClickListener {
                    sound.playTap()
                    if (doShuffle()) { dlg.dismiss(); sound.resumeBg() }
                }
            }
            root.findViewById<View>(R.id.btn_go_retry).setOnClickListener {
                sound.playTap(); dlg.dismiss(); newGame(); sound.resumeBg()
            }
            root.findViewById<View>(R.id.btn_go_home).setOnClickListener {
                sound.playTap(); dlg.dismiss(); finish()
            }
            dlg.show()
            val dm = resources.displayMetrics
            dlg.window?.setLayout((dm.widthPixels * 0.88).toInt(),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        } catch (e: Exception) {
            AlertDialog.Builder(this, R.style.SketchDialog)
                .setTitle("😔 Game Over!")
                .setMessage("Score: ${"%,d".format(engine.score)}")
                .setPositiveButton("Retry") { _, _ -> newGame(); sound.resumeBg() }
                .setNegativeButton("Home")  { _, _ -> finish() }
                .setCancelable(false).show()
        }
    }

    private fun showWin() {
        AlertDialog.Builder(this, R.style.SketchDialog).setTitle("🎉  You reached 2048!")
            .setMessage("Amazing! Score: ${"%,d".format(engine.score)}\n\nKeep going for a new record!")
            .setPositiveButton("Keep Going") { d, _ -> d.dismiss(); engine.clearWin() }
            .setNegativeButton("New Game") { _, _ -> newGame() }.show()
    }

    private fun newGame() {
        SaveManager.clear(this, gridSize)
        engine.reset()
        board.setEngine(engine)
        shownWin             = false
        shownNewBestThisGame = false
        unlockedMilestones.clear()
        sessionBest = engine.bestScore
        updateUI()
    }

    private fun showNewBest(onDone: () -> Unit) {
        try {
            sound.playCelebrate()
            var doneCalled = false
            fun finishOnce() {
                if (!doneCalled) {
                    doneCalled = true
                    onDone()
                }
            }
            val dlg = android.app.Dialog(this)
            dlg.window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            dlg.setCancelable(true)
            val root = layoutInflater.inflate(R.layout.dialog_new_best, null)
            dlg.setContentView(root)
            root.findViewById<TextView>(R.id.tv_new_best).text = "%,d".format(engine.score)
            root.findViewById<View>(R.id.btn_congrats_continue).setOnClickListener {
                sound.playTap(); dlg.dismiss()
            }
            dlg.setOnDismissListener { finishOnce() }
            dlg.show()
            val dm = resources.displayMetrics
            dlg.window?.setLayout((dm.widthPixels * 0.85).toInt(),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        } catch (_: Exception) { onDone() }
    }

    private fun showMilestone(value: Int) {
        try {
            sound.playCelebrate()
            val dlg = android.app.Dialog(this)
            dlg.window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            dlg.setCancelable(true)
            val root = layoutInflater.inflate(R.layout.dialog_milestone, null)
            dlg.setContentView(root)
            root.findViewById<TextView>(R.id.tv_milestone_value).text = "%,d".format(value)
            root.findViewById<View>(R.id.btn_milestone_continue).setOnClickListener {
                sound.playTap()
                dlg.dismiss()
            }
            dlg.show()
            val dm = resources.displayMetrics
            dlg.window?.setLayout((dm.widthPixels * 0.85).toInt(),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        } catch (_: Exception) {}
    }

    private fun showFilter() {
        ThemeFilterDialog.show(this, sound) {
            board.refresh()
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}