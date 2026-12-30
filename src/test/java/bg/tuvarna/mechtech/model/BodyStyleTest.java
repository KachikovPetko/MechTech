package bg.tuvarna.mechtech.model;

import bg.tuvarna.mechtech.TestData;
import bg.tuvarna.mechtech.model.enums.BodyStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class BodyStyleTest {

    @ParameterizedTest
    @CsvSource({"Volkswagen,Golf 6,HATCHBACK", "Opel,Astra H,HATCHBACK", "Renault,Clio,HATCHBACK", "Hyundai,i30,HATCHBACK",
            "BMW,120d,HATCHBACK", "Skoda,Octavia,WAGON", "Audi,A4 Avant,WAGON", "BMW,X5,SUV", "Dacia,Duster,SUV", "Audi,Q7,SUV",
            "Ford,Transit,VAN", "Mercedes-Benz,Sprinter 316,VAN", "Porsche,911,SPORT", "Porsche,Cayenne,SUV", "Ferrari,458 Italia,SPORT",
            "BMW,320d,SEDAN", "Toyota,Corolla,SEDAN", "Mercedes-Benz,C 220,SEDAN", "Непозната,Марка,SEDAN"})
    void isGuessedFromMakeAndModel(String make, String model, BodyStyle expected) {
        assertThat(BodyStyle.guess(make, model)).isEqualTo(expected);
    }

    @Test
    void choiceByHandWins() {
        Car car = TestData.car(1, 1000);
        assertThat(car.getShape()).isEqualTo(BodyStyle.HATCHBACK);
        car.setBodyStyle(BodyStyle.WAGON);
        assertThat(car.getShape()).isEqualTo(BodyStyle.WAGON);
    }

    @ParameterizedTest
    @EnumSource(BodyStyle.class)
    void everyShapeHasAModelFile(BodyStyle style) {
        assertThat(getClass().getResource("/static/models/" + style.getFile() + ".glb")).isNotNull();
    }
}
