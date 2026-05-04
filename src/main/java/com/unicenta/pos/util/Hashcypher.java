//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2024 uniCenta
//    https://unicenta.com
//
//    This file is part of uniCenta oPOS
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//   uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.unicenta.pos.util;

import java.awt.Component;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import com.unicenta.beans.JPasswordDialog;
import com.unicenta.pos.forms.AppLocal;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing and authentication utility.
 *
 * Supported hash formats (in order of security):
 *   bcrypt:$2a$...  — current standard, produced by hashString()
 *   sha1:...        — legacy read-only, no longer produced for new passwords
 *   plain:...       — legacy read-only, accepted for migration only
 *   empty:          — represents a blank/no password
 *
 * On next password change, any legacy hash is automatically upgraded to bcrypt.
 */
public class Hashcypher {

    private static final int BCRYPT_ROUNDS = 12;

    public Hashcypher() {
    }

    /**
     * Verifies a plain-text password against any stored hash format.
     * Accepts bcrypt, sha1 and plain hashes for backward compatibility.
     */
    public static boolean authenticate(String sPassword, String sHashPassword) {
        if (sHashPassword == null || sHashPassword.isEmpty() || sHashPassword.startsWith("empty:")) {
            return sPassword == null || sPassword.isEmpty();
        }
        if (sHashPassword.startsWith("bcrypt:")) {
            String storedHash = sHashPassword.substring("bcrypt:".length());
            return BCrypt.checkpw(sPassword == null ? "" : sPassword, storedHash);
        }
        if (sHashPassword.startsWith("sha1:")) {
            // Legacy SHA-1 — read-only, accepts existing hashes but does not create new ones
            return sHashPassword.equals(hashSha1(sPassword));
        }
        if (sHashPassword.startsWith("plain:")) {
            // Legacy plain text — read-only, accepted for migration only
            return sHashPassword.equals("plain:" + sPassword);
        }
        // Fallback: treat stored value as plain text (very old records)
        return sHashPassword.equals(sPassword);
    }

    /**
     * Returns true if the stored hash is not in bcrypt format and should be upgraded.
     */
    public static boolean needsUpgrade(String sHashPassword) {
        if (sHashPassword == null || sHashPassword.isEmpty()) {
            return false;
        }
        return !sHashPassword.startsWith("bcrypt:") && !sHashPassword.startsWith("empty:");
    }

    /**
     * Hashes a password using bcrypt (work factor 12).
     * Returns "empty:" for null or blank passwords.
     */
    public static String hashString(String sPassword) {
        if (sPassword == null || sPassword.isEmpty()) {
            return "empty:";
        }
        return "bcrypt:" + BCrypt.hashpw(sPassword, BCrypt.gensalt(BCRYPT_ROUNDS));
    }

    /**
     * Legacy SHA-1 hash — used only for verifying existing stored hashes.
     */
    @SuppressWarnings("deprecated")
    private static String hashSha1(String sPassword) {
        if (sPassword == null || sPassword.isEmpty()) {
            return "empty:";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            md.update(sPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] res = md.digest();
            return "sha1:" + StringUtils.byte2hex(res);
        } catch (NoSuchAlgorithmException e) {
            return "plain:" + sPassword;
        }
    }

    /**
     * Shows a dialog to set a new password without verifying the old one.
     * Returns the new bcrypt hash, or null if cancelled or passwords don't match.
     */
    public static String changePassword(Component parent) {
        String sPassword = JPasswordDialog.showEditPassword(parent,
                AppLocal.getIntString("label.Password"),
                AppLocal.getIntString("label.passwordnew"),
                new ImageIcon(Hashcypher.class.getResource("/com/unicenta/images/password.png")));
        if (sPassword != null) {
            String sPassword2 = JPasswordDialog.showEditPassword(parent,
                    AppLocal.getIntString("label.Password"),
                    AppLocal.getIntString("label.passwordrepeat"),
                    new ImageIcon(Hashcypher.class.getResource("/com/unicenta/images/password.png")));
            if (sPassword2 != null) {
                if (sPassword.equals(sPassword2)) {
                    return Hashcypher.hashString(sPassword);
                } else {
                    JOptionPane.showMessageDialog(parent,
                            AppLocal.getIntString("message.changepassworddistinct"),
                            AppLocal.getIntString("message.title"),
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }
        return null;
    }

    /**
     * Shows dialogs to verify the old password and set a new one.
     * Returns the new bcrypt hash, or null if cancelled or authentication fails.
     */
    public static String changePassword(Component parent, String sOldPassword) {
        String sPassword = JPasswordDialog.showEditPassword(parent,
                AppLocal.getIntString("label.Password"),
                AppLocal.getIntString("label.passwordold"),
                new ImageIcon(Hashcypher.class.getResource("/com/unicenta/images/password.png")));
        if (sPassword != null) {
            if (Hashcypher.authenticate(sPassword, sOldPassword)) {
                return changePassword(parent);
            } else {
                JOptionPane.showMessageDialog(parent,
                        AppLocal.getIntString("message.BadPassword"),
                        AppLocal.getIntString("message.title"),
                        JOptionPane.WARNING_MESSAGE);
            }
        }
        return null;
    }
}
