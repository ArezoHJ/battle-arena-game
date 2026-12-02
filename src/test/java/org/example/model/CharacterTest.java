package org.example.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterTest {
    @Test
    void attackReducesOpponentHpWithinCharacterDamageRange() {
        Warrior warrior = new Warrior();
        Mage mage = new Mage();

        int damage = warrior.attack(mage);

        assertTrue(damage >= 5 && damage <= 15);
        assertEquals(90 - damage, mage.getHp());
    }

    @Test
    void damageNeverReducesHpBelowZero() {
        Mage mage = new Mage();

        int damage = mage.receiveDamage(500);

        assertEquals(90, damage);
        assertEquals(0, mage.getHp());
        assertTrue(!mage.isAlive());
    }

    @Test
    void healingNeverExceedsMaximumHp() {
        Mage mage = new Mage();
        mage.receiveDamage(10);

        mage.useSpecial(null);

        assertEquals(90, mage.getHp());
        assertEquals(mage.getMaxHP(), mage.getHp());
    }

    @Test
    void warriorDefendHalvesTheNextAttackAndOnlyThatAttack() {
        Warrior warrior = new Warrior();
        warrior.useSpecial(null);

        assertEquals(5, warrior.receiveDamage(11));
        assertEquals(11, warrior.receiveDamage(11));
    }

    @Test
    void rangerPreciseShotDealsDamageInItsSpecialRange() {
        Ranger ranger = new Ranger();
        Mage mage = new Mage();

        ranger.useSpecial(mage);

        int damage = 90 - mage.getHp();
        assertTrue(damage >= 12 && damage <= 20);
    }

    @Test
    void allCharacterTypesHaveDifferentMaxHPAndCanAttack() {
        Character[] characters = {new Warrior(), new Mage(), new Ranger()};

        assertEquals(120, characters[0].getMaxHP());
        assertEquals(90, characters[1].getMaxHP());
        assertEquals(105, characters[2].getMaxHP());
        for (Character character : characters) {
            assertTrue(character.attack(new Warrior()) >= 0);
        }
    }
}
