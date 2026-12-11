package com.x88king.familylauncher

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import java.util.Collections

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

object AppOrderStorage {
    private const val PREFS = "launcher_prefs"
    private const val KEY_ORDER = "parent_app_order"

    fun loadOrderedInstalledApps(context: Context): MutableList<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, 0)
        val byPackage = linkedMapOf<String, AppEntry>()

        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            if (pkg == context.packageName) continue
            if (!byPackage.containsKey(pkg)) {
                byPackage[pkg] = AppEntry(
                    label = ri.loadLabel(pm).toString(),
                    packageName = pkg,
                    icon = ri.loadIcon(pm)
                )
            }
        }

        val savedOrderJson = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ORDER, null) ?: return byPackage.values.toMutableList()

        val result = mutableListOf<AppEntry>()
        val array = JSONArray(savedOrderJson)
        for (i in 0 until array.length()) {
            val pkg = array.getString(i)
            byPackage.remove(pkg)?.let { result.add(it) }
        }
        // إضافة أي تطبيقات جديدة في نهاية الشبكة
        result.addAll(byPackage.values)
        return result
    }

    fun saveOrder(context: Context, list: List<AppEntry>) {
        val array = JSONArray()
        list.forEach { array.put(it.packageName) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDER, array.toString())
            .apply()
    }
}

class AppGridAdapter(
    private val apps: MutableList<AppEntry>,
    private val onAppClick: (AppEntry) -> Unit,
    private val onOrderChanged: (List<AppEntry>) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {

    private var reorderMode = false

    fun setReorderMode(enabled: Boolean) {
        reorderMode = enabled
        notifyDataSetChanged()
    }

    fun moveItem(position: Int, delta: Int): Int {
        val target = position + delta
        if (target < 0 || target >= apps.size) return position
        Collections.swap(apps, position, target)
        notifyItemMoved(position, target)
        onOrderChanged(apps)
        return target
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app_card, parent, false)
        return AppViewHolder(v)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val item = apps[position]
        holder.ivIcon.setImageDrawable(item.icon)
        holder.tvName.text = item.label
        holder.tvReorderHint.visibility = if (reorderMode) View.VISIBLE else View.GONE

        holder.itemView.setOnClickListener { onAppClick(item) }
        holder.itemView.setOnFocusChangeListener { view, hasFocus ->
            view.animate()
                .scaleX(if (hasFocus) 1.08f else 1.0f)
                .scaleY(if (hasFocus) 1.08f else 1.0f)
                .setDuration(140)
                .start()
            view.isActivated = hasFocus && reorderMode
        }
    }

    override fun getItemCount(): Int = apps.size

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
        val tvName: TextView = view.findViewById(R.id.tvAppName)
        val tvReorderHint: TextView = view.findViewById(R.id.tvReorderHint)
    }
}
