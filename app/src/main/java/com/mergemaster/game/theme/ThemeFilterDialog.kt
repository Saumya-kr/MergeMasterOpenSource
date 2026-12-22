package com.mergemaster.game.theme

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.RadioButton
import android.widget.TextView
import com.mergemaster.game.PrefsManager
import com.mergemaster.game.R
import com.mergemaster.game.sound.SoundManager

/**
 * Shared theme filter dialog.
 */
object ThemeFilterDialog {

    fun show(activity: Activity, sound: SoundManager, onThemeApplied: () -> Unit) {
        val dlg = Dialog(activity)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.setContentView(R.layout.dialog_filter)

        val radioC: RadioButton = dlg.findViewById(R.id.radio_classic)
        val radioR: RadioButton = dlg.findViewById(R.id.radio_retro)
        val radioA: RadioButton = dlg.findViewById(R.id.radio_anime)
        val radioS: RadioButton = dlg.findViewById(R.id.radio_sketch)
        val tvAnimeBadge: TextView = dlg.findViewById(R.id.tv_anime_badge)
        val tvSketchBadge: TextView = dlg.findViewById(R.id.tv_sketch_badge)

        var selected = PrefsManager.getTheme(activity)

        fun updateUI() {
            radioC.isChecked = selected == "Classic"
            radioR.isChecked = selected == "Retro"
            radioA.isChecked = selected == "Anime"
            radioS.isChecked = selected == "Sketch"

            tvAnimeBadge.text = "Pastel & Soft"
            tvAnimeBadge.setTextColor(Color.parseColor("#776E65"))

            tvSketchBadge.text = "White & Pencil"
            tvSketchBadge.setTextColor(Color.parseColor("#776E65"))
        }

        fun selectTheme(name: String) {
            sound.playTap()
            selected = name
            updateUI()
        }

        updateUI()

        dlg.findViewById<View>(R.id.btn_theme_classic).setOnClickListener { selectTheme("Classic") }
        dlg.findViewById<View>(R.id.btn_theme_retro).setOnClickListener   { selectTheme("Retro") }
        dlg.findViewById<View>(R.id.btn_theme_anime).setOnClickListener   { selectTheme("Anime") }
        dlg.findViewById<View>(R.id.btn_theme_sketch).setOnClickListener  { selectTheme("Sketch") }

        dlg.findViewById<Button>(R.id.btn_apply).setOnClickListener {
            sound.playTap()
            PrefsManager.saveTheme(activity, selected)
            ThemeManager.set(selected)
            onThemeApplied()
            dlg.dismiss()
        }

        dlg.show()
        val dm = activity.resources.displayMetrics
        dlg.window?.setLayout(
            (dm.widthPixels * 0.92).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }
}
