/*
 * =-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=
 * DD Poker - Source Code
 * Copyright (c) 2003-2026 Doug Donohoe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * For the full License text, please see the LICENSE.txt file
 * in the root directory of this project.
 *
 * The "DD Poker" and "Donohoe Digital" names and logos, as well as any images,
 * graphics, text, and documentation found in this repository (including but not
 * limited to written documentation, website content, and marketing materials)
 * are licensed under the Creative Commons Attribution-NonCommercial-NoDerivatives
 * 4.0 International License (CC BY-NC-ND 4.0). You may not use these assets
 * without explicit written permission for any uses not covered by this License.
 * For the full License text, please see the LICENSE-CREATIVE-COMMONS.txt file
 * in the root directory of this project.
 *
 * For inquiries regarding commercial licensing of this source code or
 * the use of names, logos, images, text, or other assets, please contact
 * doug [at] donohoe [dot] info.
 * =-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=
 */
package com.donohoedigital.games.poker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies the dealer button advances exactly one player per hand, including when the
 * player holding it is removed between hands.
 */
public class PokerTableButtonTest extends AbstractPokerTest
{
    private PokerTable table_;

    @BeforeEach
    public void seatPlayers()
    {
        // practice games check the manual button cheat before moving the button, which
        // needs GUI config that isn't loaded here - online games skip that check
        game_.setOnlineGameID("test-online-game");

        table_ = table(1);
        for (int i = 0; i < 5; i++)
        {
            seat(table_, i, i + 1, 1000);
        }
        table_.setButton(1);
    }

    @Test
    public void buttonMovesOnceWhenItsPlayerIsRemoved()
    {
        table_.startNewHand();
        assertEquals(1, table_.getButton(), "first hand leaves the button where it was dealt");

        table_.removePlayer(1);
        assertEquals(2, table_.getButton());

        table_.startNewHand();
        assertEquals(2, table_.getButton(), "removal already moved the button for this hand");

        table_.startNewHand();
        assertEquals(3, table_.getButton(), "normal movement resumes");
    }

    @Test
    public void buttonMovesToNextRemainingPlayerWhenSeveralAreRemoved()
    {
        table_.startNewHand();
        table_.removePlayer(1);
        table_.removePlayer(2);

        table_.startNewHand();
        assertEquals(3, table_.getButton());
    }

    @Test
    public void removingAnotherPlayerDoesNotAffectButton()
    {
        table_.startNewHand();
        table_.removePlayer(3);

        table_.startNewHand();
        assertEquals(2, table_.getButton());
    }

    /**
     * The first hand never moves the button, so there is no move to skip - and the skip
     * must not be left over for the second hand.
     */
    @Test
    public void removalBeforeFirstHandDoesNotFreezeButtonOnSecond()
    {
        table_.removePlayer(1);

        table_.startNewHand();
        assertEquals(2, table_.getButton());

        table_.startNewHand();
        assertEquals(3, table_.getButton());
    }
}
