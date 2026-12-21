package net.prototux.aare.audio

import android.os.Build
import android.os.Looper
import android.os.Process
import android.system.Os
import net.prototux.aare.privileged.HelperCaller
import net.prototux.aare.root.RootHandover

/**
 * The root audio helper, run by [RootAudio] the way scrcpy and Shizuku run a helper:
 * `su -c "CLASSPATH=<apk> app_process / net.prototux.aare.audio.SuAudioMain <appPackage>"`.
 *
 * It serves the very [ShellAudioService] the Shizuku helper does, as the shell uid on Android 12+
 * or system uid (1000) on Android 10–11 (see [asUidFromTheStart]): the same binder, so root gets
 * everything Shizuku does. The binder goes back to AARE by a broadcast only this start's token
 * opens ([RootHandover]). The helper ends when AARE closes its stdin, or dies, after stopping every
 * capture (the phone gets its sound back).
 * No minification in release (optimization disabled), so the class survives under this exact name.
 */
object SuAudioMain {
    const val ACTION = "net.prototux.aare.AUDIO_HELPER"

    @JvmStatic
    fun main(args: Array<String>) {
        val targetUid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SHELL_UID else SYSTEM_UID
        if (Process.myUid() == 0) return asUidFromTheStart(args, targetUid)
        val appPackage = args.getOrNull(0) ?: return
        val token = RootHandover.readToken() ?: return
        // A bare app_process main thread has no Looper, and the system context (ActivityThread's
        // systemMain, behind ShellAudioService's context and AudioManager) creates a Handler on
        // the calling thread: without this it fails with "Can't create handler inside thread ...
        // that has not called Looper.prepare()". Shizuku's process has one already.
        Looper.prepareMainLooper()
        val system = helperSystemContext()
        // Serves AARE's uid only: without it, no helper (AARE sees no binder come).
        val appUid = HelperCaller.ofPackage(system, appPackage)
        if (appUid == HelperCaller.UNKNOWN) { System.err.println("no uid for $appPackage"); return }
        val service = ShellAudioService(null, appUid)
        val pkg = callerPackageForUid()
        runCatching { actAsShellApp(system, pkg, Process.myUid()) }.onFailure { System.err.println("could not act as $pkg: ${describeFailure(it)}") }
        // Sent as the current uid (shell on 12+, system on 10–11): a package of another uid would be refused.
        val ctx = ShellContext(system, pkg)
        if (!RootHandover.handBack(ctx, ACTION, appPackage, token, service)) service.destroy()
        Thread {
            runCatching { while (System.`in`.read() >= 0) Unit }
            service.destroy() // stops every capture, then exits
        }.apply { isDaemon = true }.start()
        Looper.loop()
    }

    /**
     * Starts this helper again as [targetUid] (shell 2000 on Android 12+, system 1000 on Android 10–11),
     * in this process (exec): the policy's recorder needs CAPTURE_AUDIO_OUTPUT, and every thread has to
     * share that uid. Changing the uid in place isn't enough: it changes only the calling thread, and
     * app_process started its binder threads, which serve AARE's calls, before main; the policy then
     * failed with "Calling uid doesn't match source uid: 0". AARE's token is still unread on stdin, which
     * the new image keeps.
     */
    private fun asUidFromTheStart(args: Array<String>, targetUid: Int) {
        try {
            Os.setgid(targetUid)
            Os.setuid(targetUid)
            // CLASSPATH (AARE's APK) comes with the environment.
            val env = System.getenv().map { (k, v) -> "$k=$v" }.toTypedArray()
            Os.execve(APP_PROCESS, arrayOf(APP_PROCESS, "/", SuAudioMain::class.java.name) + args, env)
        } catch (e: Exception) {
            System.err.println("could not start again as uid $targetUid: ${describeFailure(e)}")
        }
    }

    private const val APP_PROCESS = "/system/bin/app_process"
}
