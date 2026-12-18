package com.example.kaleidoscopecuisine.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Форма черепахи (Stuffy'n'Funs): метка для принудительной плавательной позы. Пока эффект активен, StuffyEvents каждый
 * тик на обеих сторонах ставит игроку позу плавания, и он ползёт по земле, как черепаха. Сама по себе эффект ничего не
 * делает: замедление, подводное дыхание и грацию дельфина выдаёт StuffyFuns отдельными ванильными эффектами.
 */
public class TurtleFormEffect extends MobEffect {
    public TurtleFormEffect() {
        super(MobEffectCategory.NEUTRAL, 0x4C9A2A);
    }
}
