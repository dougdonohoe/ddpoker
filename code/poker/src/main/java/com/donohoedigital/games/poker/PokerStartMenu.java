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
/*
 * PokerStartMenu.java
 *
 * Created on November 10, 2004, 9:39 AM
 */

package com.donohoedigital.games.poker;

import com.donohoedigital.base.Utils;
import com.donohoedigital.config.Prefs;
import com.donohoedigital.config.PropertyConfig;
import com.donohoedigital.games.comms.EngineMessage;
import com.donohoedigital.games.config.EngineConstants;
import com.donohoedigital.games.config.GameButton;
import com.donohoedigital.games.engine.*;
import com.donohoedigital.games.poker.engine.PokerConstants;
import com.donohoedigital.gui.*;
import com.zookitec.layout.ComponentEF;
import com.zookitec.layout.ExplicitConstraints;
import com.zookitec.layout.ExplicitLayout;
import com.zookitec.layout.MathEF;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.prefs.Preferences;

/**
 * @author donohoe
 */
@SuppressWarnings({"AssignmentToStaticFieldFromInstanceMethod"})
public class PokerStartMenu extends StartMenu
{
    private static final Logger logger = LogManager.getLogger(PokerStartMenu.class);

    private static final String STATIC_MESSAGE_URL = "https://static.ddpoker.com/message.html";
    private static final String STATIC_MESSAGE_HASH_KEY = "static.message.hash";
    private static final String STATIC_MESSAGE_NO_SHOW_KEY = "motd";

    private static boolean messageCheck = true;
    private static boolean staticMessageCheck = true;
    private static boolean firstTimeMusic = true;

    private PlayerProfile profile_ = null;
    private DDLabel label_;
    private boolean bProfileCheck_ = false;

    /**
     * Creates a new instance of PokerStartMenu
     */
    public PokerStartMenu()
    {
    }

    /**
     * Layout the container - place text where desired and add other
     * components
     */
    @Override
    protected void layoutMenu(DDPanel base, JComponent helptext)
    {
        // big suit buttons
        DDPanel bigbuttons = new DDPanel();
        base.add(bigbuttons, BorderLayout.WEST);
        ExplicitLayout elayout = new ExplicitLayout();
        bigbuttons.setLayout(elayout);
        addBigButton(bigbuttons, "practice", -18, 85);
        addBigButton(bigbuttons, "analysis", 240, 85);
        addBigButton(bigbuttons, "pokerclock", 102 + 3, 205);
        addBigButton(bigbuttons, "online", 102, 0);
        elayout.setPreferredLayoutSize(MathEF.constant(430), MathEF.constant(450));

        // right side controls
        DDPanel rightbase = new DDPanel();
        rightbase.setBorderLayoutGap(10, 0);
        base.add(rightbase, BorderLayout.CENTER);

        DDPanel controlbase = new DDPanel();
        controlbase.setBorderLayoutGap(7, 0);
        controlbase.setBorder(new DDBevelBorder("BrushedMetal", DDBevelBorder.LOWERED));
        rightbase.add(controlbase, BorderLayout.CENTER);
        controlbase.add(helptext, BorderLayout.CENTER);

        DDPanel ctrlbuttonbase = new DDPanel();
        controlbase.add(GuiUtils.CENTER(ctrlbuttonbase), BorderLayout.NORTH);
        ctrlbuttonbase.setLayout(new GridLayout(1, 4, 0, 0));
        addControlButton(ctrlbuttonbase, "exit");
        addControlButton(ctrlbuttonbase, "calc");
        addControlButton(ctrlbuttonbase, "options");
        addControlButton(ctrlbuttonbase, "register");
        addControlButton(ctrlbuttonbase, "support");
        addControlButton(ctrlbuttonbase, "help");

        //
        // player profile
        //

        // set flag indicating we should do a profile check
        bProfileCheck_ = true;

        // base panel setup
        DDPanel playerInfo = new DDPanel(GuiManager.DEFAULT, STYLE);
        playerInfo.setBorderLayoutGap(0, 5);
        playerInfo.setBorder(BorderFactory.createCompoundBorder(
                new DDBevelBorder("BrushedMetal", DDBevelBorder.RAISED),
                BorderFactory.createEmptyBorder(5, 5, 5, 5))
        );

        // add to bottom of menu's center panel (mouse over text is in CENTER)
        rightbase.add(playerInfo, BorderLayout.SOUTH);

        // current profile info
        label_ = new InitLabel(GuiManager.DEFAULT, "ProfileSummary");
        playerInfo.add(label_, BorderLayout.CENTER);
        label_.setText(PropertyConfig.getMessage("msg.profile.empty"));
        label_.setVerticalAlignment(SwingConstants.TOP);
        label_.setHorizontalAlignment(SwingConstants.LEFT);

        // button
        EngineButtonListener listener = new EngineButtonListener(context_, this, gamephase_.getButtonNameFromParam("profile"));
        DDImageButton button = new DDImageButton(listener.getGameButton().getName());
        button.addActionListener(listener);
        playerInfo.add(GuiUtils.NORTH(button), BorderLayout.WEST);

        // get profile
        profile_ = PlayerProfileOptions.getDefaultProfile();
    }

    private void addControlButton(JComponent parent, String sName)
    {
        EngineButtonListener listener = new EngineButtonListener(context_, this, gamephase_.getButtonNameFromParam(sName));
        DDImageButton practice = new DDImageButton(listener.getGameButton().getName());
        practice.addActionListener(listener);
        parent.add(practice);
    }

    private void addBigButton(JComponent parent, String sName,
                              int x, int y)
    {
        EngineButtonListener listener = new EngineButtonListener(context_, this, gamephase_.getButtonNameFromParam(sName));
        DDImageButton practice = new DDImageButton(listener.getGameButton().getName());
        practice.addActionListener(listener);
        parent.add(practice, new ExplicitConstraints(practice,
                                                     MathEF.constant(x), MathEF.constant(y),
                                                     ComponentEF.preferredWidth(practice),
                                                     ComponentEF.preferredHeight(practice)));
    }

    @Override
    protected javax.swing.border.Border getHelpTextBorder()
    {
        return BorderFactory.createEmptyBorder(0, 10, 5, 10);
    }

    /**
     * we override to do nothing
     */
    @Override
    protected void addButtons(DDPanel parent)
    {
        // we don't use the standard MenuPhase button positions
    }

    /**
     * Returns false if profile check hasn't happened
     */
    @Override
    public boolean processButton(GameButton button)
    {
        // if we need to do a profile check, skip button presses to
        // avoid processing Enter key press right after startup
        // and before dialog displayed        
        if (bProfileCheck_) return false;
        return super.processButton(button);
    }

    /**
     * license agreement check
     */
    private void licenseCheck()
    {
        String key = "agreed";
        Preferences prefs = Prefs.getUserPrefs("license");
        if (!prefs.getBoolean(key, false))
        {
            License lic = (License) context_.processPhaseNow("License", null);

            GameButton result = (GameButton) lic.getResult();
            if (result.getName().startsWith("yes"))
            {
                prefs.putBoolean(key, true);
            }
            else
            {
                System.exit(0);
            }
        }
    }


    /**
     * profile check
     */
    private void profileCheck()
    {
        // Check the profile.
        if (profile_ == null)
        {
            ProfileList list = PlayerProfileOptions.getPlayerProfileList(engine_, context_);
            profile_ = (PlayerProfile) list.newProfile("startmenu");
            if (profile_ != null)
            {
                list.rememberProfile(profile_);
            }
        }
        updateProfileLabel();
        bProfileCheck_ = false;

        // play background music
        if (profile_ != null && isStartMenu())
        {
            EngineUtils.startBackgroundMusic(gamephase_, firstTimeMusic);
            firstTimeMusic = false;
        }

        // Show the message posted at static.ddpoker.com, if it changed since last shown
        if (staticMessageCheck && isStartMenu())
        {
            staticMessageCheck = false;
            checkStaticMessage();
        }

        // Only do server code if enabled
        boolean enabled = PokerUtils.isOptionOn(EngineConstants.OPTION_ONLINE_ENABLED);

        // Perform message check the first time the start menu is displayed.  Runs off the EDT
        // so a down server doesn't stall the start menu while the connection times out.
        if (enabled && messageCheck && profile_ != null && PokerUtils.isOptionOn(PokerConstants.OPTION_AUTO_CHECK_UPDATE))
        {
            String LASTMSG_KEY = "lastmsg";

            // get last msg key and check for update
            Preferences prefs = DDOption.getOptionPrefs(engine_.getPrefsNodeName() + "/ddmsg");
            long last = prefs.getLong(LASTMSG_KEY, 0);

            DDMessageCheck.checkUpdateAsync(last, profile_.getName(), msg -> {
                if (msg == null || msg.getString(EngineMessage.PARAM_DDMSG) == null) return;

                // user may have moved on while the request was in flight - don't interrupt them,
                // and don't record the message so it is shown next launch
                if (context_.getCurrentUIPhase() != this) return;

                prefs.putLong(LASTMSG_KEY, msg.getLong(EngineMessage.PARAM_DDMSG_ID));
                String userMessage = msg.getString(EngineMessage.PARAM_DDMSG);
                PokerUtils.displayInformationDialog(context_, userMessage, "msg.windowtitle.ddmsgMessage", null);
            });
        }

        messageCheck = false;

        // Ask GitHub whether a newer DD Poker has been released.  Independent of the DD message
        // check above: GitHub is not a DD server, so neither the online-servers option nor a
        // player profile is required.  Runs off the EDT and stays quiet unless there is news.
        if (isStartMenu() && PokerUtils.isOptionOn(PokerConstants.OPTION_AUTO_CHECK_UPDATE))
        {
            UpdateCheck.checkAtStartup(context_, () -> context_.getCurrentUIPhase() == this);
        }
    }

    /**
     * Fetch {@link #STATIC_MESSAGE_URL} off the EDT and display it unless the user chose
     * "do not show".  A changed message (compared by hash) clears that choice.  Failures and
     * empty content are silent.
     */
    private void checkStaticMessage()
    {
        new SwingWorker<String, Void>()
        {
            @Override
            protected String doInBackground()
            {
                return fetchStaticMessage();
            }

            @Override
            protected void done()
            {
                String message;
                try
                {
                    message = get();
                }
                catch (Exception e)
                {
                    return;
                }
                if (message == null || message.isBlank()) return;

                // don't interrupt a user who moved on; message will be shown next launch
                if (context_.getCurrentUIPhase() != PokerStartMenu.this) return;

                // new message - forget any earlier "do not show" so this one is displayed
                EnginePrefs prefs = engine_.getPrefsNode();
                String hash = hash(message);
                if (!hash.equals(prefs.getString(STATIC_MESSAGE_HASH_KEY, null)))
                {
                    prefs.put(STATIC_MESSAGE_HASH_KEY, hash);
                    Prefs.getUserPrefs(EnginePrefs.NODE_DIALOG_PHASE).remove(STATIC_MESSAGE_NO_SHOW_KEY);
                }

                // shown every launch until user checks "do not show" (dialog checks the key itself)
                EngineUtils.displayInformationDialog(context_, message, "msg.windowtitle.motd", STATIC_MESSAGE_NO_SHOW_KEY);
            }
        }.execute();
    }

    /**
     * @return contents of {@link #STATIC_MESSAGE_URL}, or null on any failure
     */
    private static String fetchStaticMessage()
    {
        try (HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(5))
                .build())
        {
            HttpRequest request = HttpRequest.newBuilder(URI.create(STATIC_MESSAGE_URL))
                    .header("User-Agent", "DD Poker/" + PokerConstants.VERSION)
                    .timeout(Duration.ofSeconds(10))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;
            return response.body().trim();
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            return null;
        }
        catch (Exception e)
        {
            logger.debug("static message check failed: {}", e.toString());
            return null;
        }
    }

    private static String hash(String s)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException(e); // SHA-256 is required of every JVM
        }
    }

    /**
     * Update profile label
     */
    private void updateProfileLabel()
    {
        if (profile_ != null)
        {
            int nPrize = profile_.getTotalPrizeMoneyEarned();
            int nSpent = profile_.getTotalMoneySpent();
            int nProfit = nPrize - nSpent;
            label_.setText(PropertyConfig.getMessage("msg.profile.summary",
                                                     Utils.encodeHTML(profile_.getName()),
                                                     nSpent,
                                                     nPrize,
                                                     nProfit));
            label_.repaint();
        }
    }

    /**
     * Private class used to ensure StartMenu is displayed
     * before profileCheck() is called
     */
    private class InitLabel extends DDLabel
    {
        boolean bCheck = true;

        public InitLabel(String sName, String sStyle)
        {
            super(sName, sStyle);
        }

        @Override
        public void paintComponent(Graphics g1)
        {
            super.paintComponent(g1);
            if (bProfileCheck_ && bCheck)
            {
                bCheck = false;
                SwingUtilities.invokeLater(
                    () -> {
                        licenseCheck();
                        profileCheck();
                    }
                );
            }
        }
    }

}
