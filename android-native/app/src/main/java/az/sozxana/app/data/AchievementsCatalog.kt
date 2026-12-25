package az.sozxana.app.data

import az.sozxana.app.domain.model.AchievementDef
import az.sozxana.app.domain.model.AchievementIcon

object AchievementsCatalog {
    val ALL: List<AchievementDef> = listOf(
        AchievementDef("first_step", "İlk addım", "İlk krossvordunu tamamla", 20, AchievementIcon.FOOTPRINTS, 1),
        AchievementDef("no_hints", "İpucusuz", "İpucu istifadə etmədən krossvord tamamla", 30, AchievementIcon.EYE, 1),
        AchievementDef("perfect_result", "Mükəmməl nəticə", "Heç bir səhv etmədən krossvord tamamla", 40, AchievementIcon.SHIELD, 1),
        AchievementDef("speed_mind", "Sürətli zəka", "Krossvordu 2 dəqiqədən tez tamamla", 35, AchievementIcon.ZAP, 1),
        AchievementDef("ten_levels", "Fəal həll edən", "10 fərqli krossvord tamamla", 75, AchievementIcon.STAR, 10),
        AchievementDef("streak_7", "Davamlı oyunçu", "Ardıcıl 7 gün Günün krossvordunu həll et", 200, AchievementIcon.FLAME, 7),
        AchievementDef("word_master", "Söz ustası", "100 krossvord tamamla", 300, AchievementIcon.CROWN, 100),
        AchievementDef("knowledge_treasure", "Bilik xəzinəsi", "Cəmi 1000 söz həll et", 250, AchievementIcon.BOOK, 1000)
    )
}
