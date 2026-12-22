package dev.kizuna.meridian.food;

import java.util.Locale;

/** 本仓的全部吃食、茶和酒：恢复几点饱食度、饱和度系数、怎么盛。数值都待用户调，对照原版面包 5 点、0.6。 */
public enum FoodKind {
    COARSE_TEA(1, 0.1F, Serving.TEA),
    GREEN_TEA(1, 0.1F, Serving.TEA),
    GINGER_TEA(1, 0.2F, Serving.TEA),
    TURBID_WINE(1, 0.1F, Serving.WINE),
    YELLOW_WINE(1, 0.2F, Serving.WINE),
    STRONG_LIQUOR(1, 0.1F, Serving.WINE),
    MANTOU(5, 0.5F, Serving.FOOD),
    SHAOBING(5, 0.6F, Serving.FOOD),
    BAOZI(6, 0.7F, Serving.FOOD),
    YANGCHUN_NOODLES(7, 0.6F, Serving.BOWL),
    WONTON(7, 0.7F, Serving.BOWL),
    CONGEE(5, 0.5F, Serving.BOWL),
    BRAISED_BEEF(8, 0.8F, Serving.FOOD),
    ROAST_CHICKEN(10, 0.8F, Serving.FOOD),
    CURED_MEAT(6, 0.8F, Serving.FOOD),
    DRIED_TOFU(4, 0.6F, Serving.FOOD),
    TEA_EGG(4, 0.6F, Serving.FOOD),
    FRIED_BEANS(2, 0.3F, Serving.FOOD),
    PICKLES(1, 0.3F, Serving.FOOD),
    RICE_CAKE(4, 0.4F, Serving.FOOD),
    TANGHULU(3, 0.2F, Serving.FOOD);

    /** 盛法：茶和酒用喝的动作，不饿也能喝；碗装的吃完还一只碗。 */
    enum Serving { TEA, WINE, FOOD, BOWL }

    private final int nutrition;
    private final float saturation;
    private final Serving serving;

    FoodKind(int nutrition, float saturation, Serving serving) {
        this.nutrition = nutrition;
        this.saturation = saturation;
        this.serving = serving;
    }

    /** 物品 ID 的路径。 */
    public String path() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int nutrition() {
        return nutrition;
    }

    float saturation() {
        return saturation;
    }

    boolean drink() {
        return serving == Serving.TEA || serving == Serving.WINE;
    }

    boolean bowl() {
        return serving == Serving.BOWL;
    }
}
