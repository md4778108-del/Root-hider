package com.localtools.apphider

/**
 * Root shell কমান্ড চালানোর জন্য ছোট্ট হেল্পার।
 * এই অ্যাপে কোথাও কোনো নেটওয়ার্ক কল নেই — শুধু লোকাল `su` শেল কমান্ড।
 */
object RootShell {

    /** ডিভাইস Root করা আছে কিনা এবং su permission পাওয়া যায় কিনা চেক করে */
    fun isRootAvailable(): Boolean {
        return runAsRoot("id").first
    }

    /**
     * একটা shell কমান্ড সরাসরি `su -c "command"` আকারে রান করে।
     * Interactive stdin-এর বদলে এভাবে চালালে Magisk সহ বেশিরভাগ root
     * ম্যানেজারে অনেক বেশি নির্ভরযোগ্যভাবে কাজ করে।
     * Pair<সফল হয়েছে কিনা, output/error টেক্সট> রিটার্ন করে — ডিবাগের জন্য কাজে লাগবে।
     */
    private fun runAsRoot(command: String): Pair<Boolean, String> {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            Pair(exitCode == 0, output.trim())
        } catch (e: Exception) {
            Pair(false, e.message ?: "unknown error")
        }
    }

    /**
     * App টা হাইড/ডিজেবল করে — আইকন লঞ্চার থেকে চলে যায়, অ্যাপ খোলা যায় না।
     * (ডেটা মুছে যায় না, শুধু বন্ধ থাকে। আবার enable করলেই আগের মতো ফিরে আসবে)
     * রিটার্ন করে Pair(সফল হয়েছে কিনা, এরর/আউটপুট মেসেজ)
     */
    fun hideApp(packageName: String): Pair<Boolean, String> {
        val result = runAsRoot("pm disable-user --user 0 $packageName")
        if (result.first) return result
        // কিছু ডিভাইসে disable-user কাজ না করলে সাধারণ disable দিয়ে চেষ্টা
        return runAsRoot("pm disable $packageName")
    }

    /** আগে হাইড করা App আবার ফিরিয়ে আনে */
    fun unhideApp(packageName: String): Pair<Boolean, String> {
        val result = runAsRoot("pm enable $packageName")
        if (result.first) return result
        return runAsRoot("pm enable-user --user 0 $packageName")
    }
}
