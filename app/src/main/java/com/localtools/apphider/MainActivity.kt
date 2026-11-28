package com.localtools.apphider

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: AppAdapter
    private lateinit var emptyText: TextView
    private lateinit var tabActive: Button
    private lateinit var tabHidden: Button
    private var fullList: List<AppItem> = emptyList()
    private var showingHidden = false
    private var currentQuery = ""
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recycler = findViewById<RecyclerView>(R.id.appList)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = AppAdapter(mutableListOf(), ::onToggleApp)
        recycler.adapter = adapter

        emptyText = findViewById(R.id.emptyText)
        tabActive = findViewById(R.id.tabActive)
        tabHidden = findViewById(R.id.tabHidden)

        tabActive.setOnClickListener { showingHidden = false; updateTabStyles(); applyFilter() }
        tabHidden.setOnClickListener { showingHidden = true; updateTabStyles(); applyFilter() }
        updateTabStyles()

        val searchBox = findViewById<EditText>(R.id.searchBox)
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s?.toString().orEmpty()
                applyFilter()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        checkRootAndLoad()
    }

    private fun updateTabStyles() {
        // যে ট্যাবে আছি সেটা হালকা বোল্ড/সিলেক্টেড দেখানোর জন্য সাধারণ alpha ব্যবহার করা হলো
        tabActive.alpha = if (showingHidden) 0.5f else 1f
        tabHidden.alpha = if (showingHidden) 1f else 0.5f
    }

    private fun checkRootAndLoad() {
        scope.launch {
            val hasRoot = withContext(Dispatchers.IO) { RootShell.isRootAvailable() }
            if (!hasRoot) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.no_root_title)
                    .setMessage(R.string.no_root_msg)
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            }
            loadApps()
        }
    }

    private fun loadApps() {
        scope.launch {
            val apps = withContext(Dispatchers.IO) { fetchInstalledApps() }
            fullList = apps
            applyFilter()
        }
    }

    private fun fetchInstalledApps(): List<AppItem> {
        val pm = packageManager
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        return installed
            .filter { it.packageName != packageName } // নিজের অ্যাপটা (App Hider) লিস্টে দেখাবে না, নিজেকে হাইড করা যাবে না
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || isSystemAppDisabled(pm, it) }
            .map {
                AppItem(
                    packageName = it.packageName,
                    label = pm.getApplicationLabel(it).toString(),
                    icon = pm.getApplicationIcon(it),
                    isHidden = !it.enabled
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun isSystemAppDisabled(pm: PackageManager, info: ApplicationInfo): Boolean {
        return try { !pm.getApplicationInfo(info.packageName, 0).enabled } catch (e: Exception) { false }
    }

    private fun onToggleApp(item: AppItem, hide: Boolean) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (hide) RootShell.hideApp(item.packageName) else RootShell.unhideApp(item.packageName)
            }
            if (result.first) {
                item.isHidden = hide
                Toast.makeText(
                    this@MainActivity,
                    if (hide) "${item.label} হাইড করা হয়েছে" else "${item.label} আবার ফিরিয়ে আনা হয়েছে",
                    Toast.LENGTH_SHORT
                ).show()
                applyFilter() // টগল করার পর app টা সাথে সাথে সঠিক ট্যাবে (active/hidden) সরে যাবে
            } else {
                val reason = if (result.second.isNotBlank()) result.second else "Root permission পাওয়া যায়নি"
                Toast.makeText(this@MainActivity, "ব্যর্থ: $reason", Toast.LENGTH_LONG).show()
                applyFilter() // সুইচটা আগের অবস্থায় ফিরিয়ে আনার জন্য রিফ্রেশ
            }
        }
    }

    /** বর্তমান ট্যাব (Active/Hidden) আর সার্চ টেক্সট দুটো একসাথে apply করে লিস্ট দেখায় */
    private fun applyFilter() {
        var result = if (showingHidden) fullList.filter { it.isHidden } else fullList.filter { !it.isHidden }
        if (currentQuery.isNotBlank()) {
            result = result.filter { it.label.contains(currentQuery, ignoreCase = true) }
        }
        adapter.updateList(result)
        emptyText.visibility = if (result.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        emptyText.text = if (showingHidden) "কোনো App হাইড করা নেই" else "কোনো সক্রিয় App নেই"
    }
}
