package com.example.core.i18n

import java.util.Locale

/** Compact dashboard labels, translated in every supported app language. */
class DashboardText private constructor(private val labels: List<String>) {
    val home get() = labels[0]
    val tasks get() = labels[1]
    val seeAll get() = labels[2]
    val more get() = labels[3]
    val noPlan get() = labels[4]
    val noTasks get() = labels[5]
    val documents get() = labels[6]
    val nutrition get() = labels[7]
    val appointment get() = labels[8]
    val day get() = labels[9]
    val dueToday get() = labels[10]
    fun completed(done:Int,total:Int) = "$done/$total ${labels[11]}"
    companion object {
        private fun row(value:String) = value.split("|").also { require(it.size==12) }
        private val english=row("Home|Today's tasks|See all|More|Not scheduled|No care scheduled today|Documents|Nutrition|Appointments|d|Today|completed")
        private val translations=mapOf(
            "tr" to row("Ana Sayfa|Bugünün Görevleri|Tümünü Gör|Diğer|Plan yok|Bugün için bakım planı yok|Belgeler|Beslenme|Randevular|gün|Bugün|tamamlandı"),
            "de" to row("Start|Heutige Aufgaben|Alle ansehen|Mehr|Nicht geplant|Heute keine Pflege geplant|Dokumente|Ernährung|Termine|Tg.|Heute|erledigt"),
            "fr" to row("Accueil|Tâches du jour|Tout voir|Plus|Non prévu|Aucun soin prévu aujourd’hui|Documents|Alimentation|Rendez-vous|j|Aujourd’hui|terminées"),
            "es" to row("Inicio|Tareas de hoy|Ver todo|Más|Sin plan|No hay cuidados para hoy|Documentos|Nutrición|Citas|d|Hoy|completadas"),
            "it" to row("Home|Attività di oggi|Vedi tutto|Altro|Non previsto|Nessuna cura prevista oggi|Documenti|Nutrizione|Appuntamenti|g|Oggi|completate"),
            "pt" to row("Início|Tarefas de hoje|Ver tudo|Mais|Sem plano|Nenhum cuidado para hoje|Documentos|Nutrição|Consultas|d|Hoje|concluídas"),
            "ja" to row("ホーム|今日のタスク|すべて見る|その他|予定なし|今日のケア予定はありません|書類|食事|予約|日|今日|完了"),
            "ko" to row("홈|오늘의 할 일|모두 보기|더 보기|계획 없음|오늘 예정된 관리가 없습니다|문서|영양|예약|일|오늘|완료"),
            "nl" to row("Home|Taken van vandaag|Alles bekijken|Meer|Niet gepland|Geen zorg gepland vandaag|Documenten|Voeding|Afspraken|d|Vandaag|voltooid")
        )
        fun forLocale(locale:Locale)=DashboardText(translations[locale.language] ?: english)
    }
}
