package com.dynast.airtether.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * AirTether UI 컴포넌트 전반에서 사용하는 공통 모서리 반경 토큰.
 */
object AirTetherRadius {
    val Small = 10.dp
    val Thumb = 12.dp
    val Input = 14.dp
    val Medium = 16.dp
    val Card = 18.dp
    val LargeCard = 20.dp
    val ProfileCard = 22.dp
    val Dialog = 28.dp
    val SegmentOuter = 18.dp
    val SegmentInner = 4.dp
}

/**
 * 테두리 두께 토큰.
 */
object AirTetherBorder {
    val Hairline = 1.dp
    val Selected = 1.5.dp
    val AvatarRing = 2.dp
}

/**
 * 투명도(Alpha) 토큰.
 */
object AirTetherAlpha {
    val GridLine = 0.08f
    val PreviewAccentSoft = 0.22f
    val PreviewGradient = 0.35f
    val GuideLine = 0.40f
    val ThumbAccent = 0.42f
    val DisabledDot = 0.45f
    val FailedCard = 0.45f
    val OverlayScrim = 0.52f
    val Border = 0.55f
    val UnfilledStar = 0.60f
    val Divider = 0.65f
    val PreviewStroke = 0.65f
    val BadgeWash = 0.70f
    val SecondaryMuted = 0.78f
    val HintSurface = 0.86f
    val ExifSurface = 0.88f
    val SurfaceTranslucent = 0.90f
    val NavDockSurface = 0.92f
    val OverlayHigh = 0.94f
}

/**
 * 컴포넌트 내부 간격 및 패딩 토큰.
 */
object AirTetherDimens {
    val Space1 = 1.dp
    val Space2 = 2.dp
    val Space3 = 3.dp
    val Space4 = 4.dp
    val Space5 = 5.dp
    val Space6 = 6.dp
    val Space7 = 7.dp
    val Space8 = 8.dp
    val Space9 = 9.dp
    val Space10 = 10.dp
    val Space12 = 12.dp
    val Space14 = 14.dp
    val Space16 = 16.dp
    val Space18 = 18.dp
    val Space24 = 24.dp
    val ViewerFrameVerticalPadding = 68.dp
    val CompactViewerBottomInset = 68.dp
    val CompactFilmstripBottomPadding = 76.dp
}

/**
 * 컴포넌트 텍스트 크기 및 자간 토큰.
 */
object AirTetherTextSize {
    val Micro = 7.sp
    val Badge = 9.sp
    val Caption = 10.sp
    val Label = 11.sp
    val Body = 12.sp
    val Title = 13.sp
    val Headline = 14.sp
    val CloseIcon = 15.sp
    val Star = 16.sp
    val LetterSpacingLabel = 0.6.sp
    val LetterSpacingHeader = 0.8.sp
    val LetterSpacingBrand = 0.4.sp
}

/**
 * 고정 UI 요소 크기 토큰.
 */
object AirTetherComponentSize {
    val StatusDotSm = 7.dp
    val StatusDotMd = 8.dp
    val ColorDot = 9.dp
    val BrandDot = 10.dp
    val ColorSwatch = 11.dp
    val EmptyDot = 12.dp
    val ColorSwatchSelected = 14.dp
    val GoogleIcon = 22.dp
    val TopBarDividerHeight = 20.dp
    val ExifDividerHeight = 24.dp
    val SettingsMiniAvatar = 28.dp
    val CloseButton = 32.dp
    val TopBarAvatar = 38.dp
    val ShutterButtonInner = 50.dp
    val SettingsProfileAvatar = 54.dp
    val SettingsHeaderHeight = 52.dp
    val ShutterButtonOuter = 64.dp
    val SettingsPopoverWidth = 360.dp
    val SettingsPopoverMaxWidth = 380.dp
    val ThumbWidth = 74.dp
    val ThumbHeight = 56.dp
    val LinearProgressSm = 4.dp
    val LinearProgressMd = 5.dp
    val LinearProgressLg = 6.dp
    val ViewerProgressWidth = 220.dp
    val DragHandleWidth = 4.dp
    val DragHandleWidthActive = 6.dp
    val DragHandleHeight = 48.dp
    val DragHandleHeightActive = 64.dp
}

/**
 * 뷰어 줌/패닝, 네트워크 기본 포트, 이미지 디코딩 크기 및 캔버스 상수.
 */
object AirTetherViewerDefaults {
    const val ZoomFit = 1f
    const val ZoomOneToOne = 2.5f
    const val ZoomMax = 5f
    const val ZoomThreshold = 1.05f
    const val PanMaxX = 600f
    const val PanMaxY = 400f
    const val PreviewAspectRatio = 3f / 2f

    const val ThumbCoilSize = 256
    const val PreviewCoilSize = 2048
    const val AvatarCoilSize = 192

    const val DefaultFtpPort = 2121
    const val DefaultPassivePort = 2122
    const val DefaultPtpPort = 15740
    const val DefaultFtpFallbackIp = "192.168.43.1"
    const val DefaultPtpHostPrefix = "192.168.0."

    val PreviewFrameBg = Color(0xFF0E131B)
    val PreviewRadialMid = Color(0xFF111827)
    val PreviewRadialEdge = Color(0xFF070A0F)
    val RawExtractedHint = Color(0xFF6EE7B7)

    val GoogleRingColors = listOf(
        Color(0xFF4285F4),
        Color(0xFF34A853),
        Color(0xFFFBBC05),
        Color(0xFFEA4335),
        Color(0xFF4285F4),
    )
}
