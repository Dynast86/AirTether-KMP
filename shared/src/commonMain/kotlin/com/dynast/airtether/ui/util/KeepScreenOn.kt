package com.dynast.airtether.ui.util

import androidx.compose.runtime.Composable

/**
 * LiveView 등 실시간 모니터링 중 기기 화면 자동 꺼짐을 방지한다.
 *
 * @param enabled true이면 화면을 계속 켜두고, false이거나 컴포지션 이탈 시 이전 상태로 복원한다.
 */
@Composable
expect fun KeepScreenOnEffect(enabled: Boolean)
