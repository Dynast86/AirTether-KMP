package com.dynast.airtether.ui.components.viewer

/**
 * LiveView 구도 가이드 오버레이 모드.
 */
enum class LiveViewGuideMode {
    NONE,
    RULE_OF_THIRDS,
    CROSSHAIR,
    ;

    fun next(): LiveViewGuideMode = when (this) {
        NONE -> RULE_OF_THIRDS
        RULE_OF_THIRDS -> CROSSHAIR
        CROSSHAIR -> NONE
    }
}

/**
 * 최근 1초(기본값) 슬라이딩 윈도우 기반으로 LiveView 수신 FPS를 계산하는 순수 추적기.
 */
class LiveViewFpsTracker(
    private val windowMs: Long = 1_000L,
) {
    private val timestamps = ArrayDeque<Long>()

    /**
     * 새 프레임 도착 시각(밀리초, 단조 증가 권장)을 기록하고 현재 추정 FPS를 반환한다.
     */
    fun recordFrame(timestampMs: Long): Float {
        if (timestamps.isNotEmpty() && timestampMs < timestamps.last()) {
            timestamps.clear()
        }
        timestamps.addLast(timestampMs)

        val cutoff = timestampMs - windowMs
        while (timestamps.size > 1 && timestamps.first() < cutoff) {
            timestamps.removeFirst()
        }

        if (timestamps.size < 2) return 0f
        val spanMs = timestamps.last() - timestamps.first()
        if (spanMs <= 0L) return 0f
        return (timestamps.size - 1) * 1_000f / spanMs
    }

    fun reset() {
        timestamps.clear()
    }
}
