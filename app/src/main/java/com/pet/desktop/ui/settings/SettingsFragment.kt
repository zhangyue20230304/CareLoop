package com.pet.desktop.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.switchmaterial.SwitchMaterial
import com.pet.desktop.R
import com.pet.desktop.careloop.reminder.MedicationReminderScheduler
import com.pet.desktop.data.local.dao.EpisodeDao
import com.pet.desktop.data.local.dao.SemanticFactDao
import com.pet.desktop.domain.model.Personality
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.util.OverlayPermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : Fragment() {

    @Inject lateinit var episodeDao: EpisodeDao
    @Inject lateinit var semanticDao: SemanticFactDao
    @Inject lateinit var petRepository: PetRepository
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreateView(inflater: LayoutInflater, c: ViewGroup?, s: Bundle?): View =
        inflater.inflate(R.layout.fragment_settings, c, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val prefs = requireContext().getSharedPreferences("sensor_config", Context.MODE_PRIVATE)

        val switches = mapOf(
            R.id.sw_camera to "camera_enabled",
            R.id.sw_sound to "sound_enabled",
            R.id.sw_motion to "motion_enabled",
            R.id.sw_light to "light_enabled"
        )
        switches.forEach { (id, key) ->
            val sw = view.findViewById<SwitchMaterial>(id)
            sw.isChecked = prefs.getBoolean(key, true)
            sw.setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }

        view.findViewById<View>(R.id.btn_clear_memory)?.setOnClickListener {
            scope.launch(Dispatchers.IO) {
                episodeDao.deleteDecayed(999f)
            }
        }

        setupPersonalitySliders(view)
        setupMedicationReminder(view)
        loadStats(view)
        loadPermissions(view)
    }

    private fun setupMedicationReminder(view: View) {
        updateMedicationReminderText(view)
        view.findViewById<Button>(R.id.btn_edit_medication_reminder)?.setOnClickListener {
            val ctx = requireContext()
            TimePickerDialog(
                ctx,
                { _, hour, minute ->
                    MedicationReminderScheduler.saveDailyReminderTime(ctx, hour, minute)
                    updateMedicationReminderText(view)
                    Toast.makeText(
                        ctx,
                        "已设置每天 ${MedicationReminderScheduler.reminderTimeText(ctx)} 提醒用药确认",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                MedicationReminderScheduler.reminderHour(ctx),
                MedicationReminderScheduler.reminderMinute(ctx),
                true
            ).show()
        }
    }

    private fun updateMedicationReminderText(view: View) {
        val ctx = context ?: return
        view.findViewById<TextView>(R.id.tv_medication_reminder_time)?.text =
            "当前提醒时间：每天 ${MedicationReminderScheduler.reminderTimeText(ctx)}"
    }

    private fun setupPersonalitySliders(view: View) {
        scope.launch {
            try {
                val state = kotlinx.coroutines.withContext(Dispatchers.IO) { petRepository.getState() }
                val p = state.personality
                view.findViewById<SeekBar>(R.id.seek_boldness)?.progress = (p.boldness * 100).toInt()
                view.findViewById<SeekBar>(R.id.seek_sociability)?.progress = (p.sociability * 100).toInt()
                view.findViewById<SeekBar>(R.id.seek_playfulness)?.progress = (p.playfulness * 100).toInt()
                view.findViewById<SeekBar>(R.id.seek_stubbornness)?.progress = (p.stubbornness * 100).toInt()
                view.findViewById<SeekBar>(R.id.seek_curiosity)?.progress = (p.curiosity * 100).toInt()

                val listener = object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                        if (!fromUser) return
                        scope.launch(Dispatchers.IO) {
                            val s = petRepository.getState()
                            val np = Personality(
                                boldness = view.findViewById<SeekBar>(R.id.seek_boldness).progress / 100f,
                                sociability = view.findViewById<SeekBar>(R.id.seek_sociability).progress / 100f,
                                playfulness = view.findViewById<SeekBar>(R.id.seek_playfulness).progress / 100f,
                                stubbornness = view.findViewById<SeekBar>(R.id.seek_stubbornness).progress / 100f,
                                curiosity = view.findViewById<SeekBar>(R.id.seek_curiosity).progress / 100f
                            )
                            petRepository.updateState(s.copy(personality = np))
                        }
                    }
                    override fun onStartTrackingTouch(sb: SeekBar) {}
                    override fun onStopTrackingTouch(sb: SeekBar) {}
                }
                view.findViewById<SeekBar>(R.id.seek_boldness)?.setOnSeekBarChangeListener(listener)
                view.findViewById<SeekBar>(R.id.seek_sociability)?.setOnSeekBarChangeListener(listener)
                view.findViewById<SeekBar>(R.id.seek_playfulness)?.setOnSeekBarChangeListener(listener)
                view.findViewById<SeekBar>(R.id.seek_stubbornness)?.setOnSeekBarChangeListener(listener)
                view.findViewById<SeekBar>(R.id.seek_curiosity)?.setOnSeekBarChangeListener(listener)
            } catch (_: Exception) {}
        }
    }

    override fun onResume() { super.onResume(); view?.let { loadPermissions(it) } }

    private fun loadStats(view: View) {
        scope.launch {
            try {
                val epCount = episodeDao.count()
                val smCount = semanticDao.activeCount()
                view.findViewById<TextView>(R.id.tv_memory_stats)?.text =
                    "情景记忆: ${epCount}条 | 语义记忆: ${smCount}条"
            } catch (_: Exception) {}
        }
    }

    private fun loadPermissions(view: View) {
        val ctx = context ?: return
        val check = { perm: String -> ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED }
        view.findViewById<TextView>(R.id.tv_perm_overlay)?.text = "悬浮窗: ${if (OverlayPermissionHelper.canDrawOverlays(ctx)) "✅" else "❌"}"
        view.findViewById<TextView>(R.id.tv_perm_camera)?.text = "摄像头: ${if (check(Manifest.permission.CAMERA)) "✅" else "❌"}"
        view.findViewById<TextView>(R.id.tv_perm_mic)?.text = "麦克风: ${if (check(Manifest.permission.RECORD_AUDIO)) "✅" else "❌"}"
    }
}
