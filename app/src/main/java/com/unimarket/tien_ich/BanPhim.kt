package com.unimarket.tien_ich

import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.inputmethod.InputMethodManager
import android.widget.EditText

/**
 * Ẩn bàn phím khi người dùng chạm ra ngoài ô nhập (Android mặc định không tự làm việc này).
 * Áp dụng cho MỌI màn hình (gắn trong UniMarketApp) và cho các bảng trượt (gọi BanPhim.gan(bang.window)).
 *
 * Cách làm: "bọc" Window.Callback của cửa sổ để xem trước mỗi lần chạm (ACTION_DOWN).
 * Nếu đang gõ trong một ô nhập mà chạm ra ngoài ô đó → ẩn bàn phím và bỏ con trỏ khỏi ô.
 * Vùng gắn tag "giu_ban_phim" (ví dụ ô nhập + nút Gửi trong phòng chat) thì giữ bàn phím để gõ tiếp.
 */
object BanPhim {

    const val TAG_GIU_BAN_PHIM = "giu_ban_phim"

    fun gan(window: Window?) {
        val w = window ?: return
        val goc = w.callback ?: return
        if (goc is BocCallback) return // đã gắn rồi
        w.callback = BocCallback(goc, w)
    }

    /** Ẩn bàn phím của một ô nhập. */
    fun an(view: View) {
        val imm = view.context.getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private class BocCallback(private val goc: Window.Callback, private val window: Window) : Window.Callback by goc {
        override fun dispatchTouchEvent(event: MotionEvent?): Boolean {
            if (event?.action == MotionEvent.ACTION_DOWN) xuLyCham(event)
            return goc.dispatchTouchEvent(event)
        }

        private fun xuLyCham(event: MotionEvent) {
            val dangGo = window.currentFocus as? EditText ?: return
            val x = event.rawX.toInt()
            val y = event.rawY.toInt()
            if (chua(dangGo, x, y)) return                       // chạm lại chính ô đang gõ
            val giu = window.decorView.findViewWithTag<View>(TAG_GIU_BAN_PHIM)
            if (giu != null && giu.isShown && chua(giu, x, y)) return // vùng nhập + nút Gửi
            an(dangGo)
            dangGo.clearFocus()
        }

        private fun chua(view: View, x: Int, y: Int): Boolean {
            val khung = Rect()
            view.getGlobalVisibleRect(khung)
            return khung.contains(x, y)
        }
    }
}
