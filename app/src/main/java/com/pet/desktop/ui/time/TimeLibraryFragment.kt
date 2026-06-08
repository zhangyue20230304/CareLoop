package com.pet.desktop.ui.time

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.pet.desktop.R

class TimeLibraryFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_time_library, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<Button>(R.id.btn_back_from_time_library).setOnClickListener {
            findNavController().navigateUp()
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val root = view ?: return
        val summary = root.findViewById<TextView>(R.id.tv_time_library_summary)
        val groupList = root.findViewById<LinearLayout>(R.id.layout_archive_group_list)
        val cards = TimeArchiveLibrary.loadCards(requireContext())
        val groups = TimeArchiveLibrary.buildGroups(cards)

        groupList.removeAllViews()
        if (groups.isEmpty()) {
            summary.text = "还没有保存的时光档案。可以返回上一页，先生成一张记忆卡片。"
            groupList.addView(emptyText("时光库还是空的。保存记忆卡片后，会在这里自动生成档案集。"))
            return
        }

        summary.text = "共有 ${cards.size} 条时光档案，已经按时期自动整理。"
        groups.forEach { group ->
            groupList.addView(createGroupRow(group))
        }
    }

    private fun createGroupRow(group: TimeArchiveLibrary.ArchiveGroup): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundResource(R.drawable.habit_card_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }

            addView(TextView(ctx).apply {
                text = group.title
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text))
            })
            addView(TextView(ctx).apply {
                text = TimeArchiveLibrary.groupSummary(group)
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text_muted))
                setPadding(0, dp(6), 0, 0)
            })
            addView(TextView(ctx).apply {
                text = "查看档案集"
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_primary))
                setPadding(0, dp(8), 0, 0)
            })
            setOnClickListener {
                findNavController().navigate(
                    R.id.action_time_library_to_archive_set,
                    bundleOf(
                        "group_id" to group.id,
                        "group_title" to group.title
                    )
                )
            }
        }
    }

    private fun emptyText(textValue: String): TextView =
        TextView(requireContext()).apply {
            text = textValue
            textSize = 15f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.care_text_muted))
            setPadding(0, dp(4), 0, 0)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
