package bg.tuvarna.mechtech.model.enums;

import java.util.Locale;
import java.util.regex.Pattern;

/** Вид каросерия - определя кой 3D модел се показва (static/models/&lt;име&gt;.glb). */
public enum BodyStyle {
    // редът е важен: по-особените видове се проверяват преди седана, който е по подразбиране
    VAN("Бус", "transit|sprinter|vito|viano|transporter|caravelle|multivan|crafter|caddy|ducato|doblo|boxer|jumper|berlingo|"
            + "partner|expert|jumpy|master|trafic|kangoo|vivaro|movano|combo|daily|tourneo|connect|hiace|proace|бус"),
    SUV("Джип / SUV", "\\bx[1-7]\\b|\\bq[2-8]\\b|\\bgl[abces]?\\b|\\bml\\b|tiguan|touareg|t-roc|t-cross|tucson|santa fe|sportage|sorento|qashqai|"
            + "x-trail|juke|duster|captur|kadjar|koleos|kuga|ecosport|rav ?4|land cruiser|\\bc-hr\\b|cr-v|hr-v|cx-\\d|kodiaq|karoq|kamiq|"
            + "forester|outlander|pajero|vitara|jimny|grand cherokee|wrangler|range rover|freelander|discovery|defender|cayenne|macan|"
            + "xc ?\\d0|mokka|antara|crossland|grandland|[23]008|5008|jeep|land rover"),
    SPORT("Спортна", "ferrari|lamborghini|porsche 911|\\b911\\b|cayman|boxster|corvette|mustang|camaro|supra|gt-?r|\\br8\\b|\\bz4\\b|"
            + "\\bsl[ck]?\\b|amg gt|mx-5|miata|gt86|brz|370z|350z|\\btt\\b|\\bi8\\b|mclaren|aston martin|maserati"),
    WAGON("Комби", "avant|touring|combi|комби|variant|estate|sw\\b|break|caravan|sportbrake|allroad|octavia|superb|\\bv[4-9]0\\b|outback"),
    HATCHBACK("Хечбек", "golf|polo|\\bup\\b|\\bid\\.?3\\b|astra|corsa|clio|megane|twingo|zoe|i10|i20|i30|ceed|rio|picanto|focus|fiesta|\\bka\\b|yaris|"
            + "auris|aygo|jazz|civic|swift|fabia|scala|rapid|ibiza|leon|punto|panda|\\b500\\b|bravo|stilo|[123]0[678]|\\bc[1-4]\\b|micra|"
            + "note|leaf|sandero|\\ba[123]\\b|\\b1(16|18|20|23|25|30)[dix]*\\b|a-class|b-class|\\b[ab] ?(1[4568]0|2[0-5]0)\\b|mini|smart|matiz|mazda ?[23]|mazda [23]"),
    SEDAN("Седан", "");

    private final String label;
    private final Pattern models;

    BodyStyle(String label, String models) {
        this.label = label;
        this.models = Pattern.compile(models);
    }

    public String getLabel() {
        return label;
    }

    /** Името на файла с модела. */
    public String getFile() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Предположение по марка и модел; ако нищо не съвпадне - седан. */
    public static BodyStyle guess(String make, String model) {
        String text = (make + " " + model).toLowerCase(Locale.ROOT);
        for (BodyStyle style : values()) {
            if (style != SEDAN && style.models.matcher(text).find()) {
                return style;
            }
        }
        return SEDAN;
    }
}
