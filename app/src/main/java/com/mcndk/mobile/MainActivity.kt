package com.mcndk.mobile

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private var process: Process? = null
    private var stdinWriter: BufferedWriter? = null

    private lateinit var tabLayout: TabLayout
    private lateinit var setupPanel: ScrollView
    private lateinit var bootTerminalPanel: ScrollView
    private lateinit var terminalOutput: TextView
    private lateinit var commandInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tabLayout = findViewById(R.id.tabLayout)
        setupPanel = findViewById(R.id.setupPanel)
        bootTerminalPanel = findViewById(R.id.bootTerminalPanel)
        terminalOutput = findViewById(R.id.terminalOutput)
        commandInput = findViewById(R.id.commandInput)

        val launchBtn = findViewById<Button>(R.id.btnLaunchBoot)
        val sendBtn = findViewById<Button>(R.id.btnSendCommand)

        tabLayout.addTab(tabLayout.newTab().setText("Setup"))
        tabLayout.addTab(tabLayout.newTab().setText("JRE Boot"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                showTab(tab.position)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        showTab(0)

        launchBtn.setOnClickListener {
            val scriptFile = extractBootScript()
            launchBootScript(scriptFile)
        }

        sendBtn.setOnClickListener {
            val line = commandInput.text.toString()
            commandInput.text.clear()
            sendToProcess(line)
        }
    }

    private fun showTab(index: Int) {
        val isBootTab = index == 1
        setupPanel.visibility = if (isBootTab) ScrollView.GONE else ScrollView.VISIBLE
        bootTerminalPanel.visibility = if (isBootTab) ScrollView.VISIBLE else ScrollView.GONE
        if (tabLayout.selectedTabPosition != index) {
            tabLayout.getTabAt(index)?.select()
        }
    }

    private fun extractBootScript(): File {
        val binDir = File(filesDir, "bin").apply { mkdirs() }
        val target = File(binDir, "mcndk_boot.sh")

        assets.open("bin/mcndk_boot.sh").use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.setReadable(true, false)
        target.setExecutable(true, false)
        return target
    }

    private fun launchBootScript(scriptFile: File) {
        stopRunningProcess()
        terminalOutput.text = ""

        val shellPath = if (File("/data/data/com.termux/files/usr/bin/bash").exists()) {
            "/data/data/com.termux/files/usr/bin/bash"
        } else {
            "/system/bin/sh"
        }

        executor.execute {
            try {
                val pb = ProcessBuilder(shellPath, scriptFile.absolutePath).apply {
                    directory(filesDir)
                    redirectErrorStream(true)
                    environment()["MCNDK_HOME"] = "/storage/emulated/0/MC-NDK"
                    environment()["PATH"] = "${File(filesDir, "bin").absolutePath}:${System.getenv("PATH")}"
                }

                val proc = pb.start()
                process = proc
                stdinWriter = BufferedWriter(OutputStreamWriter(proc.outputStream))

                var switchedToBootTab = false
                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val currentLine = line ?: continue

                        if (!switchedToBootTab && currentLine.contains("MCNDK_JRE_BOOT_READY")) {
                            switchedToBootTab = true
                            runOnUiThread { showTab(1) }
                        }

                        runOnUiThread {
                            terminalOutput.append(currentLine + "\n")
                        }
                    }
                }

                val exitCode = proc.waitFor()
                runOnUiThread {
                    terminalOutput.append("\n[Process exited with code $exitCode]\n")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    terminalOutput.append("\n[Launch error: ${e.message}]\n")
                }
            }
        }
    }

    private fun sendToProcess(input: String) {
        executor.execute {
            try {
                stdinWriter?.apply {
                    write(input)
                    newLine()
                    flush()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    terminalOutput.append("\n[Input error: ${e.message}]\n")
                }
            }
        }
    }

    private fun stopRunningProcess() {
        try {
            stdinWriter?.close()
        } catch (_: Exception) {
        }
        stdinWriter = null
        process?.destroy()
        process = null
    }

    override fun onDestroy() {
        stopRunningProcess()
        executor.shutdownNow()
        super.onDestroy()
    }
}
