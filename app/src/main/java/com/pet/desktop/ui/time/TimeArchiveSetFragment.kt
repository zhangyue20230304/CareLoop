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
import org.json.JSONObject

class TimeArchiveSetFragment : Fragment() {

    private val groupId: String by lazy { requireArguments().getString("group_id").orEmpty() }
    private val groupTitle: String by lazy { requireArguments().getString("group_title").orEmpty() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_time_archive_set, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<Button>(R.id.btn_back_to_time_library).setOnClickListener {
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
        val title = root.findViewById<TextView>(R.id.tv_archive_set_title)
        val summary = root.findViewById<TextView>(R.id.tv_archive_set_summary)
        val list = root.findViewById<LinearLayout>(R.id.layout_archive_set_list)
        val cards = TimeArchiveLibrary.cardsForGroup(
            TimeArchiveLibrary.loadCards(requireContext()),
            groupId.ifBlank { "all" }
        )

        title.text = groupTitle.ifBlank { "全部时光" }
        summary.text = if (cards.isEmpty()) {
            "这个档案集里还没有内容。"
        } else {
            "这里有 ${cards.size} 条时光档案，点开后可以查看照片、故事和继续补充。"
        }

        list.removeAllViews()
        if (cards.isEmpty()) {
            list.addView(emptyText("暂时没有可查看的档案。"))
            return
        }
        cards.forEach { item ->
            list.addView(createCardRow(item))
        }
    }

    private fun createCardRow(item: JSONObject): View {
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
                text = TimeArchiveLibrary.titleOf(item)
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text))
            })
            addView(TextView(ctx).apply {
                text = TimeArchiveLibrary.metaOf(item)
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text_muted))
                setPadding(0, dp(5), 0, 0)
            })
            addView(TextView(ctx).apply {
                text = TimeArchiveLibrary.oneLineSummary(item)
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_text))
                setPadding(0, dp(6), 0, 0)
            })
            addView(TextView(ctx).apply {
                text = "打开时光档案"
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.care_primary))
                setPadding(0, dp(8), 0, 0)
            })
            setOnClickListener {
                findNavController().navigate(
                    R.id.action_archive_set_to_memory_detail,
                    bundleOf("memory_id" to item.optString("id"))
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
