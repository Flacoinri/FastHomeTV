package com.fasthometv.launcher

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class AppEntry(
    val pkg: String,
    val label: String,
    val icon: Drawable,
    val banner: Drawable?,
    val launch: Intent,
    val accentColor: Int,
    val isFav: Boolean = false
)

/**
 * fixedWidthPx > 0 -> ancho fijo (fila horizontal del Dock). 0 -> ancho de columna (grilla).
 */
class AppAdapter(
    private val fixedWidthPx: Int,
    private val showPinBadge: Boolean,
    private val onClick: (AppEntry) -> Unit,
    private val onLong: (AppEntry) -> Unit,
    private val onFocused: (AppEntry) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppEntry> = emptyList()
    private var lightMode: Boolean = false
    private val stableIdRegistry = HashMap<String, Long>()
    private var nextStableId = 1L

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        val pkg = items[position].pkg
        return synchronized(stableIdRegistry) {
            stableIdRegistry.getOrPut(pkg) { nextStableId++ }
        }
    }

    fun submit(list: List<AppEntry>) {
        val samePkgs = items.size == list.size && items.indices.all {
            items[it].pkg == list[it].pkg && items[it].isFav == list[it].isFav
        }
        items = list
        if (!samePkgs) {
            notifyDataSetChanged()
        }
    }

    fun setLightMode(isLight: Boolean) {
        if (lightMode != isLight) {
            lightMode = isLight
            notifyDataSetChanged()
        }
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val card: View = v.findViewById(R.id.card)
        val focusHaloWrap: View = v.findViewById(R.id.focusHaloWrap)
        val focusHaloRing: View = v.findViewById(R.id.focusHaloRing)
        val tileBox: View = v.findViewById(R.id.tileBox)
        val focusBorder: View = v.findViewById(R.id.focusBorder)
        val icon: ImageView = v.findViewById(R.id.icon)
        val banner: ImageView = v.findViewById(R.id.banner)
        val pinBadge: TextView = v.findViewById(R.id.pinBadge)
        val label: TextView = v.findViewById(R.id.label)
        var pulseAnimator: ObjectAnimator? = null

        init {
            tileBox.clipToOutline = true
            focusBorder.isDuplicateParentStateEnabled = true
            // BlurMaskFilter necesita capa por software para verse en todas las versiones de Android TV
            focusHaloRing.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        if (fixedWidthPx > 0) {
            v.layoutParams = RecyclerView.LayoutParams(
                fixedWidthPx,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: VH) {
        holder.pulseAnimator?.cancel()
        holder.pulseAnimator = null
        super.onViewRecycled(holder)
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val app = items[position]
        val density = h.itemView.resources.displayMetrics.density

        if (app.banner != null) {
            h.banner.setImageDrawable(app.banner)
            h.banner.visibility = View.VISIBLE
            h.icon.visibility = View.GONE
        } else {
            h.icon.setImageDrawable(app.icon)
            h.icon.visibility = View.VISIBLE
            h.banner.visibility = View.GONE
        }

        h.card.contentDescription = if (app.isFav) "${app.label}, fijada en el Dock" else app.label
        h.pinBadge.visibility = if (showPinBadge && app.isFav) View.VISIBLE else View.GONE
        h.label.text = app.label

        h.focusBorder.setBackgroundResource(
            if (lightMode) R.drawable.bg_card_light else R.drawable.bg_card
        )

        // Resplandor (glow) exterior con el color vivo propio de la app
        h.focusHaloRing.background = GlowDrawable(
            glowColor = GlowDrawable.vividGlowColor(app.accentColor),
            insetPx = 9f * density,
            cornerRadiusPx = 16f * density
        )

        applySelectionVisuals(h, h.card.isFocused, density, animateScale = false)

        h.card.isLongClickable = true
        var longPressHandled = false
        h.card.setOnClickListener {
            if (longPressHandled) {
                longPressHandled = false
                return@setOnClickListener
            }
            onClick(app)
        }
        h.card.setOnLongClickListener {
            longPressHandled = true
            onLong(app)
            true
        }
        h.card.setOnKeyListener { _, keyCode, event ->
            val isOkKey = keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_INFO) {
                    longPressHandled = true
                    onLong(app)
                    return@setOnKeyListener true
                }
                if (isOkKey && (event.isLongPress || event.repeatCount == 2)) {
                    if (!longPressHandled) {
                        longPressHandled = true
                        onLong(app)
                    }
                    return@setOnKeyListener true
                }
                if (isOkKey && event.repeatCount == 0) {
                    longPressHandled = false
                }
            } else if (event.action == KeyEvent.ACTION_UP && isOkKey && longPressHandled) {
                longPressHandled = false
                return@setOnKeyListener true
            }
            false
        }
        h.card.setOnFocusChangeListener { _, focused ->
            applySelectionVisuals(h, focused, density, animateScale = true)
            if (focused) {
                onFocused(app)
            }
        }
    }

    private fun applySelectionVisuals(
        h: VH,
        focused: Boolean,
        density: Float,
        animateScale: Boolean
    ) {
        h.pulseAnimator?.cancel()
        h.pulseAnimator = null

        if (focused) {
            h.focusHaloRing.visibility = View.VISIBLE
            h.focusHaloRing.alpha = 1f
            h.focusHaloRing.scaleX = 1f
            h.focusHaloRing.scaleY = 1f

            // Respiración suave del brillo (sin deformar el mosaico)
            val pulse = ObjectAnimator.ofPropertyValuesHolder(
                h.focusHaloRing,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.6f, 1.0f)
            ).apply {
                duration = 1200L
                interpolator = AccelerateDecelerateInterpolator()
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                start()
            }
            h.pulseAnimator = pulse

            // Nombre de la app resaltado de forma sobria (sin cápsula)
            h.label.background = null
            h.label.setTextColor(if (lightMode) Color.parseColor("#0F172A") else Color.WHITE)
            h.label.setTypeface(null, Typeface.BOLD)
            h.tileBox.elevation = 0f
            h.itemView.translationZ = 6f * density
        } else {
            h.focusHaloRing.visibility = View.INVISIBLE
            h.label.background = null
            val uColor = if (lightMode) Color.parseColor("#334155") else Color.parseColor("#94A3B8")
            h.label.setTextColor(uColor)
            h.label.setTypeface(null, Typeface.NORMAL)
            h.tileBox.elevation = 0f
            h.itemView.translationZ = 0f
        }

        val targetScale = if (focused) 1.08f else 1f
        if (animateScale) {
            h.focusHaloWrap.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(140L)
                .start()
        } else {
            h.focusHaloWrap.scaleX = targetScale
            h.focusHaloWrap.scaleY = targetScale
        }
    }
}
