package dev.kizuna.meridian.food;

import java.util.Locale;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 茶酒食具：能拿在手里，也能摆在桌上。描边照朝南的样子写，由方块转向；模型和贴图由工作区的脚本生成。 */
public enum Tableware {
    CELADON_TEACUP(SoundType.DECORATED_POT, Block.box(5.5, 0, 5.5, 10.5, 2.5, 10.5)),
    WINE_EWER(SoundType.DECORATED_POT, Block.box(5, 0, 6, 11, 6.5, 10)),
    WINE_BOWL(SoundType.DECORATED_POT, Block.box(5.5, 0, 5.5, 10.5, 2.5, 10.5)),
    /** 就是姜茶那只壶：同一个物品，平时能喝，对着桌面就摆下。 */
    GINGER_TEA(SoundType.DECORATED_POT, Block.box(4.5, 0, 6, 11.5, 3.5, 10), FoodKind.GINGER_TEA);

    final SoundType sound;
    final VoxelShape outline;
    /** 用哪样吃喝的物品摆出来；空着就是自己另有物品。 */
    final FoodKind served;

    Tableware(SoundType sound, VoxelShape outline) {
        this(sound, outline, null);
    }

    Tableware(SoundType sound, VoxelShape outline, FoodKind served) {
        this.sound = sound;
        this.outline = outline;
        this.served = served;
    }

    /** 方块和物品 ID 的路径。 */
    public String path() {
        return name().toLowerCase(Locale.ROOT);
    }
}
