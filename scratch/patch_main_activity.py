import os

path = r'd:\current using file\Projects\entitykart-enterprise-ecommerce-microservices\android\app\src\main\java\com\example\entitykart\MainActivity.kt'
with open(path, 'r', encoding='utf-8') as f:
    code = f.read()

import_insert = """import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.activity.result.contract.ActivityResultContracts
"""

if 'import android.webkit.WebChromeClient' not in code:
    code = code.replace('import android.webkit.WebViewClient', 'import android.webkit.WebViewClient\n' + import_insert)

launcher_code = """
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris: Array<Uri>? = if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            if (data?.data != null) {
                arrayOf(data.data!!)
            } else if (data?.clipData != null) {
                val count = data.clipData!!.itemCount
                val list = mutableListOf<Uri>()
                for (i in 0 until count) {
                    list.add(data.clipData!!.getItemAt(i).uri)
                }
                list.toTypedArray()
            } else {
                null
            }
        } else {
            null
        }
        fileUploadCallback?.onReceiveValue(uris)
        fileUploadCallback = null
    }
"""

if 'filePickerLauncher' not in code:
    code = code.replace('@Volatile private var webViewRef: WebView? = null', '@Volatile private var webViewRef: WebView? = null\n' + launcher_code)

chrome_client_code = """
                        webView.webChromeClient = object : WebChromeClient() {
                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                activity.fileUploadCallback?.onReceiveValue(null)
                                activity.fileUploadCallback = filePathCallback

                                return try {
                                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                        type = "image/*"
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                        }
                                    }
                                    activity.filePickerLauncher.launch(Intent.createChooser(intent, "Select Photo"))
                                    true
                                } catch (e: Exception) {
                                    activity.fileUploadCallback?.onReceiveValue(null)
                                    activity.fileUploadCallback = null
                                    false
                                }
                            }
                        }
"""

if 'webView.webChromeClient =' not in code:
    target = 'webView.webViewClient = object : WebViewClient() {'
    code = code.replace(target, chrome_client_code + '\n                        ' + target)

with open(path, 'w', encoding='utf-8') as f:
    f.write(code)

print('Updated MainActivity.kt successfully with WebChromeClient!')
