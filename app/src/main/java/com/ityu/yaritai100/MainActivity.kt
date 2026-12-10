package com.ityu.yaritai100

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** アプリアイコンから起動したときは、やりたいこと100のページを開くだけ。 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(APP_URL)))
        BucketWidget.requestSync(this)
        finish()
    }
}
