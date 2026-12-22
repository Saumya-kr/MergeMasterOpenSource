package com.mergemaster.game

import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.mergemaster.game.theme.ThemeManager
import kotlin.math.abs

class GameBoardView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null, def: Int = 0
) : View(ctx, attrs, def) {

    var engine: GameEngine? = null; private set
    var onSwipe: ((Direction) -> Unit)? = null

    // ── Layout ──────────────────────────────────────────────────
    private var gs = 4; private var cellSz=0f; private var gap=0f; private var cr=0f

    // ── Slide animation ─────────────────────────────────────────
    private var slideMoves: List<TileMovement.Move> = emptyList()
    private var slideT = 1f          // 0→1 animation progress
    private var isSliding = false

    // ── Animation arrays — sized for max grid (8x8) ──────────────
    private val MAX_GRID = 8
    private val mergeScale = Array(MAX_GRID) { FloatArray(MAX_GRID) { 1f } }
    private val spawnScale = Array(MAX_GRID) { FloatArray(MAX_GRID) { 1f } }
    private val spawnAlpha = Array(MAX_GRID) { FloatArray(MAX_GRID) { 1f } }

    // ── Paints ──────────────────────────────────────────────────
    private val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tilePaint  = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;isFakeBoldText=true;typeface=Typeface.DEFAULT_BOLD}
    private val strokePaint= Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE; strokeWidth=4f; color=Color.parseColor("#333333")}

    // ── Swipe ────────────────────────────────────────────────────
    private var sx=0f; private var sy=0f
    private val swipeMin get()=80f*resources.displayMetrics.density

    // ────────────────────────────────────────────────────────────

    fun setEngine(eng: GameEngine) {
        engine = eng; gs = eng.gridSize
        for (r in 0 until MAX_GRID) for (c in 0 until MAX_GRID) {
            mergeScale[r][c] = 1f; spawnScale[r][c] = 1f; spawnAlpha[r][c] = 1f
        }
        recalcLayout(); invalidate()
    }

    private fun recalcLayout() {
        val sz=minOf(width,height).toFloat()
        if(sz<=0) return
        gap=sz*0.03f; cellSz=(sz-gap*(gs+1))/gs; cr=cellSz*0.1f
    }

    override fun onSizeChanged(w:Int,h:Int,ow:Int,oh:Int) { recalcLayout() }

    // ── Public animation API ─────────────────────────────────────

    fun animateSlide(moves: List<TileMovement.Move>, onDone: ()->Unit) {
        if (moves.none{it.fromRow!=it.toRow||it.fromCol!=it.toCol}) { onDone(); return }
        slideMoves=moves; slideT=0f; isSliding=true
        ValueAnimator.ofFloat(0f,1f).apply{
            duration=120; interpolator=DecelerateInterpolator()
            addUpdateListener{slideT=it.animatedValue as Float; invalidate()}
            addListener(object:AnimatorListenerAdapter(){override fun onAnimationEnd(a:android.animation.Animator){isSliding=false;slideMoves=emptyList();invalidate();onDone()}})
        }.start()
    }

    fun animateMerge(positions: List<TilePosition>, onDone: () -> Unit) {
        if (positions.isEmpty()) { onDone(); return }
        var done = 0
        positions.forEach { (r, c) ->
            if (r >= MAX_GRID || c >= MAX_GRID) { if (++done == positions.size) onDone(); return@forEach }
            mergeScale[r][c] = 0.85f
            ValueAnimator.ofFloat(0.85f, 1.2f, 1f).apply {
                duration = 180; interpolator = OvershootInterpolator(4f)
                addUpdateListener { mergeScale[r][c] = it.animatedValue as Float; invalidate() }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: android.animation.Animator) {
                        mergeScale[r][c] = 1f
                        if (++done == positions.size) onDone()
                    }
                })
            }.start()
        }
    }

    fun animateSpawn(pos: TilePosition) {
        val r = pos.row; val c = pos.col
        if (r >= MAX_GRID || c >= MAX_GRID) return
        spawnScale[r][c] = 0f; spawnAlpha[r][c] = 0f
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 160; interpolator = OvershootInterpolator(2f)
            addUpdateListener {
                val f = it.animatedValue as Float
                spawnScale[r][c] = f; spawnAlpha[r][c] = f; invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) {
                    spawnScale[r][c] = 1f; spawnAlpha[r][c] = 1f
                }
            })
        }.start()
    }

    fun refresh() = invalidate()

    // ── Drawing ──────────────────────────────────────────────────

    override fun onDraw(canvas: Canvas) {
        val eng=engine?:return
        val theme=ThemeManager.current
        val total=gap*(gs+1)+cellSz*gs

        // Board background
        boardPaint.color=theme.boardBg()
        canvas.drawRoundRect(RectF(0f,0f,total,total),cr*2,cr*2,boardPaint)

        // Empty cell backgrounds
        for(r in 0 until gs) for(c in 0 until gs){
            val rect = cellRect(r,c,1f)
            tilePaint.color=theme.emptyTileBg(); tilePaint.alpha=255
            canvas.drawRoundRect(rect,cr,cr,tilePaint)
            if (theme.name == "Sketch") {
                strokePaint.alpha = 255
                canvas.drawRoundRect(rect,cr,cr,strokePaint)
            }
        }

        if(isSliding) drawSlide(canvas, theme)
        else drawNormal(canvas, eng, theme)
    }

    private fun drawSlide(canvas: Canvas, theme: com.mergemaster.game.theme.TileTheme) {
        for(m in slideMoves) {
            val fx=tileCx(m.fromCol); val fy=tileCy(m.fromRow)
            val tx=tileCx(m.toCol);  val ty=tileCy(m.toRow)
            val cx=lerp(fx,tx,slideT); val cy=lerp(fy,ty,slideT)
            val al=if(m.fadeOut) 1f-(slideT*0.7f) else 1f
            drawTileXY(canvas,cx,cy,m.value,1f,al,theme)
        }
    }

    private fun drawNormal(canvas: Canvas, eng: GameEngine, theme: com.mergemaster.game.theme.TileTheme) {
        for(r in 0 until gs) for(c in 0 until gs) {
            val v=eng.getGridValue(r,c); if(v==0) continue
            val sc=mergeScale[r][c]*spawnScale[r][c].let{if(it<1f)it else 1f}.let{if(mergeScale[r][c]!=1f)mergeScale[r][c] else it}
            val finalSc = if(spawnScale[r][c]<1f) spawnScale[r][c] else mergeScale[r][c]
            val al=spawnAlpha[r][c]
            drawTileXY(canvas,tileCx(c),tileCy(r),v,finalSc,al,theme)
        }
    }

    private fun drawTileXY(canvas: Canvas, cx: Float, cy: Float, value: Int, scale: Float, alpha: Float, theme: com.mergemaster.game.theme.TileTheme) {
        val style=theme.getStyle(value)
        val half=cellSz/2f*scale
        val rect=RectF(cx-half,cy-half,cx+half,cy+half)
        val a=(alpha*255).toInt().coerceIn(0,255)
        tilePaint.color=style.bgColor; tilePaint.alpha=a
        canvas.drawRoundRect(rect,cr*scale,cr*scale,tilePaint)
        
        if (theme.name == "Sketch") {
            strokePaint.alpha=a
            canvas.drawRoundRect(rect,cr*scale,cr*scale,strokePaint)
        }

        val txt=value.toString()
        textPaint.textSize=cellSz*when{txt.length<=2->0.44f;txt.length==3->0.35f;txt.length==4->0.27f;else->0.21f}*scale
        textPaint.color=style.textColor; textPaint.alpha=a
        val m=textPaint.fontMetrics
        canvas.drawText(txt,cx,cy-(m.ascent+m.descent)/2f,textPaint)
    }

    private fun tileCx(col: Int)=gap+col*(cellSz+gap)+cellSz/2f
    private fun tileCy(row: Int)=gap+row*(cellSz+gap)+cellSz/2f
    private fun cellRect(r: Int,c: Int,sc: Float):RectF{val cx=tileCx(c);val cy=tileCy(r);val h=cellSz/2f*sc;return RectF(cx-h,cy-h,cx+h,cy+h)}
    private fun lerp(a:Float,b:Float,t:Float)=a+(b-a)*t

    // ── Touch ────────────────────────────────────────────────────

    override fun onTouchEvent(e: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{sx=e.x;sy=e.y}
            MotionEvent.ACTION_UP->{
                val dx=e.x-sx; val dy=e.y-sy
                if(abs(dx)<swipeMin&&abs(dy)<swipeMin){parent?.requestDisallowInterceptTouchEvent(false);return true}
                val dir=if(abs(dx)>=abs(dy)){if(dx>0)Direction.RIGHT else Direction.LEFT}else{if(dy>0)Direction.DOWN else Direction.UP}
                onSwipe?.invoke(dir)
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            MotionEvent.ACTION_CANCEL->parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }

    override fun onMeasure(w:Int,h:Int){val s=MeasureSpec.getSize(w);setMeasuredDimension(s,s)}
}
