//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2018 uniCenta & previous Openbravo POS works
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

package com.unicenta.pos.sales;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.unicenta.basic.BasicException;
import com.unicenta.data.loader.DataRead;
import com.unicenta.data.loader.Datas;
import com.unicenta.data.loader.PreparedSentence;
import com.unicenta.data.loader.SentenceExec;
import com.unicenta.data.loader.SentenceFind;
import com.unicenta.data.loader.SentenceList;
import com.unicenta.data.loader.SerializerRead;
import com.unicenta.data.loader.SerializerReadString;
import com.unicenta.data.loader.SerializerWriteBasic;
import com.unicenta.data.loader.SerializerWriteString;
import com.unicenta.data.loader.Session;
import com.unicenta.pos.forms.AppLocal;
import com.unicenta.pos.inventory.AttributeSetInfo;
import lombok.extern.slf4j.Slf4j;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * @author adrianromero
 */
public class JProductAttEdit2 extends javax.swing.JDialog {
    private static final Logger log = LoggerFactory.getLogger(JProductAttEdit2.class);

  private SentenceFind attsetSent;
  private SentenceList attvaluesSent;
  private SentenceList attinstSent;
  private SentenceList attinstSent2;
  private SentenceFind attsetinstExistsSent;

  private SentenceExec attsetSave;
  private SentenceExec attinstSave;

  private List<JProductAttEditI> itemslist;
  private String attsetid;
  private String attInstanceId;
  private String attInstanceDescription;

  private boolean ok;
  private boolean selectionOnlyMode = false;
  private boolean oversellAllowed = false;
  private SentenceList attsetinstListSent;
  private SentenceList attsetinstListWithStockSent;
  private String stockProductId = null;
  private String stockLocationId = null;
  private JComboBox<AttSetInstanceEntry> selectionCombo;
  private javax.swing.JLabel stockTotalLabel;

  /**
   * Creates new form JProductAttEdit
   */
  private JProductAttEdit2(java.awt.Frame parent, boolean modal) {
    super(parent, modal);
  }

  /**
   * Creates new form JProductAttEdit
   */
  private JProductAttEdit2(java.awt.Dialog parent, boolean modal) {
    super(parent, modal);
  }

  private void init(Session s) {

    initComponents();

    attsetSave = new PreparedSentence(s,
            "INSERT INTO attributesetinstance (ID, ATTRIBUTESET_ID, DESCRIPTION) VALUES (?, ?, ?)",
            new SerializerWriteBasic(Datas.STRING, Datas.STRING, Datas.STRING));
    attinstSave = new PreparedSentence(s,
            "INSERT INTO attributeinstance(ID, ATTRIBUTESETINSTANCE_ID, ATTRIBUTE_ID, VALUE) VALUES (?, ?, ?, ?)",
            new SerializerWriteBasic(Datas.STRING, Datas.STRING, Datas.STRING, Datas.STRING));

    attsetSent = new PreparedSentence(s,
            "SELECT ID, NAME FROM attributeset WHERE ID = ?",
            SerializerWriteString.INSTANCE,
            (DataRead dr) -> new AttributeSetInfo(dr.getString(1), dr.getString(2)));
    attsetinstExistsSent = new PreparedSentence(s,
//                "SELECT ID FROM attributesetinstance WHERE ATTRIBUTESET_ID = ? AND DESCRIPTION = ?",
            "SELECT ID, DESCRIPTION FROM attributesetinstance WHERE ATTRIBUTESET_ID = ? AND DESCRIPTION = ?",
            new SerializerWriteBasic(Datas.STRING, Datas.STRING),
            SerializerReadString.INSTANCE);

    attinstSent = new PreparedSentence(s, "SELECT A.ID, A.NAME, " + s.DB.CHAR_NULL() + ", " + s.DB.CHAR_NULL() + " " +
            "FROM attributeuse AU JOIN attribute A ON AU.ATTRIBUTE_ID = A.ID " +
            "WHERE AU.ATTRIBUTESET_ID = ? " +
            "ORDER BY AU.LINENO",
            SerializerWriteString.INSTANCE,
            (DataRead dr) -> new AttributeInstInfo(dr.getString(1), dr.getString(2), dr.getString(3), dr.getString(4)));
    attinstSent2 = new PreparedSentence(s, "SELECT A.ID, A.NAME, AI.ID, AI.VALUE " +
            "FROM attributeuse AU JOIN attribute A ON AU.ATTRIBUTE_ID = A.ID LEFT OUTER JOIN attributeinstance AI ON AI.ATTRIBUTE_ID = A.ID " +
            "WHERE AU.ATTRIBUTESET_ID = ? AND AI.ATTRIBUTESETINSTANCE_ID = ?" +
            "ORDER BY AU.LINENO",
            new SerializerWriteBasic(Datas.STRING, Datas.STRING),
            (DataRead dr) -> new AttributeInstInfo(dr.getString(1), dr.getString(2), dr.getString(3), dr.getString(4)));
    attvaluesSent = new PreparedSentence(s, "SELECT VALUE FROM attributevalue WHERE ATTRIBUTE_ID = ? ORDER BY VALUE",
            SerializerWriteString.INSTANCE,
            SerializerReadString.INSTANCE);

    attsetinstListSent = new PreparedSentence(s,
            "SELECT ID, DESCRIPTION FROM attributesetinstance WHERE ATTRIBUTESET_ID = ? ORDER BY DESCRIPTION",
            SerializerWriteString.INSTANCE,
            (DataRead dr) -> new AttSetInstanceEntry(dr.getString(1), dr.getString(2), -1.0));

    attsetinstListWithStockSent = new PreparedSentence(s,
            "SELECT asi.ID, asi.DESCRIPTION, COALESCE(sc.units, 0) " +
            "FROM attributesetinstance asi " +
            "LEFT JOIN stockcurrent sc ON asi.id = sc.attributesetinstance_id " +
            "AND sc.product = ? AND sc.location = ? " +
            "WHERE asi.ATTRIBUTESET_ID = ? ORDER BY asi.DESCRIPTION",
            new SerializerWriteBasic(Datas.STRING, Datas.STRING, Datas.STRING),
            (DataRead dr) -> new AttSetInstanceEntry(dr.getString(1), dr.getString(2), dr.getDouble(3)));

    getRootPane().setDefaultButton(m_jButtonOK);
  }

  /**
   * @param parent
   * @param s
   * @return
   */
  public static JProductAttEdit2 getAttributesEditor(Component parent, Session s) {

    Window window = SwingUtilities.getWindowAncestor(parent);

    JProductAttEdit2 myMsg;
    if (window instanceof Frame) {
      myMsg = new JProductAttEdit2((Frame) window, true);
    } else {
      myMsg = new JProductAttEdit2((Dialog) window, true);
    }
    myMsg.init(s);
    myMsg.applyComponentOrientation(parent.getComponentOrientation());
    return myMsg;
  }

  /**
   * @param attsetid
   * @param attsetinstid
   * @throws BasicException
   */
  public void editAttributes(String attsetid, String attsetinstid) throws BasicException {

    if (attsetid == null) {
//            throw new BasicException(AppLocal.getIntString("message.attsetnotexists"));
      throw new BasicException(AppLocal.getIntString("message.cannotfindattributes"));
    } else {

      this.attsetid = attsetid;
      this.attInstanceId = null;
      this.attInstanceDescription = null;

      this.ok = false;

      // get attsetinst values
      AttributeSetInfo asi = (AttributeSetInfo) attsetSent.find(attsetid);

      if (asi == null) {
//                throw new BasicException(AppLocal.getIntString("message.attsetnotexists"));
        throw new BasicException(AppLocal.getIntString("message.cannotfindattributes"));
      }

      setTitle(asi.getName());

      itemslist = new ArrayList<>();

      if (selectionOnlyMode) {
        List<AttSetInstanceEntry> instances;
        if (stockProductId != null && stockLocationId != null) {
          instances = attsetinstListWithStockSent.list(new Object[]{stockProductId, stockLocationId, attsetid});
        } else {
          instances = attsetinstListSent.list(attsetid);
        }

        double totalStock = instances.stream()
            .filter(e -> e.units > 0)
            .mapToDouble(e -> e.units)
            .sum();
        String totalText = (totalStock == Math.floor(totalStock))
            ? String.valueOf((int) totalStock) : String.valueOf(totalStock);
        stockTotalLabel = new javax.swing.JLabel(
            "Stock total: " + totalText + " uds.");
        stockTotalLabel.setFont(new java.awt.Font("Dialog", java.awt.Font.BOLD, 13));
        stockTotalLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 4, 8, 4));
        jPanel2.add(stockTotalLabel);

        selectionCombo = new JComboBox<>();
        selectionCombo.setFont(new java.awt.Font("Dialog", 0, 14));
        selectionCombo.setPreferredSize(new java.awt.Dimension(300, 40));
        for (AttSetInstanceEntry entry : instances) {
          selectionCombo.addItem(entry);
        }
        jPanel2.add(selectionCombo);
        m_jKeys.setVisible(false);
      } else {
        List<AttributeInstInfo> attinstinfo = attsetinstid == null
                ? attinstSent.list(attsetid)
                : attinstSent2.list(attsetid, attsetinstid);

        for (AttributeInstInfo aii : attinstinfo) {

          JProductAttEditI item;

          List<String> values = attvaluesSent.list(aii.getAttid());
          if (values.isEmpty()) {
            item = new JProductAttEditItem(aii.getAttid(), aii.getAttname(), aii.getValue(), m_jKeys);
          } else {
            item = new JProductAttListItem(aii.getAttid(), aii.getAttname(), aii.getValue(), values);
          }

          itemslist.add(item);
          jPanel2.add(item.getComponent());
        }

        if (itemslist.size() > 0) {
          itemslist.get(0).assignSelection();
        }
      }
    }
  }

  /**
   * @return
   */
  public boolean isOK() {
    return ok;
  }

  /**
   * @return
   */
  public String getAttributeSetInst() {
    return attInstanceId;
  }

  /**
   * @return
   */
  public String getAttributeSetInstDescription() {
    return attInstanceDescription;
  }

  public void setSelectionOnlyMode(boolean selectionOnlyMode) {
    this.selectionOnlyMode = selectionOnlyMode;
  }

  public void setOversellAllowed(boolean allowed) {
    this.oversellAllowed = allowed;
  }

  public void setStockContext(String productId, String locationId) {
    this.stockProductId = productId;
    this.stockLocationId = locationId;
  }

  private static class AttSetInstanceEntry {
    private final String id;
    private final String description;
    private final double units;

    AttSetInstanceEntry(String id, String description, double units) {
      this.id = id;
      this.description = description;
      this.units = units;
    }

    @Override
    public String toString() {
      if (units <= 0) return description + " (sin stock)";
      String u = (units == Math.floor(units)) ? String.valueOf((int) units) : String.valueOf(units);
      return description + " (Disp: " + u + ")";
    }
  }

  private static class AttributeInstInfo {

    private final String attid;
    private final String attname;
    private String id;
    private String value;

    public AttributeInstInfo(String attid, String attname, String id, String value) {
      this.attid = attid;
      this.attname = attname;
      this.id = id;
      this.value = value;
    }

    /**
     * @return the attid
     */
    public String getAttid() {
      return attid;
    }

    /**
     * @return the attname
     */
    public String getAttname() {
      return attname;
    }

    /**
     * @return the id
     */
    public String getId() {
      return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(String id) {
      this.id = id;
    }

    /**
     * @return the value
     */
    public String getValue() {
      return value;
    }

    /**
     * @param value the value to set
     */
    public void setValue(String value) {
      this.value = value;
    }
  }

  /**
   * This method is called from within the constructor to
   * initialize the form.
   * WARNING: Do NOT modify this code. The content of this method is
   * always regenerated by the Form Editor.
   */
  @SuppressWarnings("unchecked")
  // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
  private void initComponents() {

    jPanel5 = new javax.swing.JPanel();
    jPanel2 = new javax.swing.JPanel();
    jPanel3 = new javax.swing.JPanel();
    jPanel4 = new javax.swing.JPanel();
    m_jKeys = new com.unicenta.editor.JEditorKeys();
    jPanel1 = new javax.swing.JPanel();
    m_jButtonCancel = new javax.swing.JButton();
    m_jButtonOK = new javax.swing.JButton();

    setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
    setPreferredSize(new java.awt.Dimension(300, 250));

    jPanel5.setFont(new java.awt.Font("Dialog", 0, 12)); // NOI18N
    jPanel5.setLayout(new java.awt.BorderLayout());

    jPanel2.setLayout(new javax.swing.BoxLayout(jPanel2, javax.swing.BoxLayout.PAGE_AXIS));
    jPanel5.add(jPanel2, java.awt.BorderLayout.NORTH);

    getContentPane().add(jPanel5, java.awt.BorderLayout.CENTER);

    jPanel3.setFont(new java.awt.Font("Dialog", 0, 12)); // NOI18N
    jPanel3.setLayout(new java.awt.BorderLayout());

    jPanel4.setLayout(new javax.swing.BoxLayout(jPanel4, javax.swing.BoxLayout.Y_AXIS));
    jPanel4.add(m_jKeys);

    jPanel3.add(jPanel4, java.awt.BorderLayout.NORTH);

    jPanel1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));

    m_jButtonCancel.setFont(new java.awt.Font("Dialog", 0, 12)); // NOI18N
    m_jButtonCancel.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/unicenta/images/cancel.png"))); // NOI18N
    m_jButtonCancel.setText(AppLocal.getIntString("button.cancel")); // NOI18N
    m_jButtonCancel.setFocusPainted(false);
    m_jButtonCancel.setFocusable(false);
    m_jButtonCancel.setMargin(new java.awt.Insets(8, 16, 8, 16));
    m_jButtonCancel.setPreferredSize(new java.awt.Dimension(110, 45));
    m_jButtonCancel.setRequestFocusEnabled(false);
    m_jButtonCancel.addActionListener(new java.awt.event.ActionListener() {
      public void actionPerformed(java.awt.event.ActionEvent evt) {
        m_jButtonCancelActionPerformed(evt);
      }
    });
    jPanel1.add(m_jButtonCancel);

    m_jButtonOK.setFont(new java.awt.Font("Dialog", 0, 12)); // NOI18N
    m_jButtonOK.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/unicenta/images/ok.png"))); // NOI18N
    m_jButtonOK.setText(AppLocal.getIntString("button.OK")); // NOI18N
    m_jButtonOK.setFocusPainted(false);
    m_jButtonOK.setFocusable(false);
    m_jButtonOK.setMargin(new java.awt.Insets(8, 16, 8, 16));
    m_jButtonOK.setPreferredSize(new java.awt.Dimension(110, 45));
    m_jButtonOK.setRequestFocusEnabled(false);
    m_jButtonOK.addActionListener(new java.awt.event.ActionListener() {
      public void actionPerformed(java.awt.event.ActionEvent evt) {
        m_jButtonOKActionPerformed(evt);
      }
    });
    jPanel1.add(m_jButtonOK);

    jPanel3.add(jPanel1, java.awt.BorderLayout.PAGE_END);

    getContentPane().add(jPanel3, java.awt.BorderLayout.EAST);

    setSize(new java.awt.Dimension(656, 388));
    setLocationRelativeTo(null);
  }// </editor-fold>//GEN-END:initComponents

  private void m_jButtonOKActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_m_jButtonOKActionPerformed

    if (selectionOnlyMode) {
      AttSetInstanceEntry selected = (AttSetInstanceEntry) selectionCombo.getSelectedItem();
      if (selected == null) {
        JOptionPane.showMessageDialog(this,
            AppLocal.getIntString("message.attinstancenotfound"),
            AppLocal.getIntString("message.title"),
            JOptionPane.WARNING_MESSAGE);
        return;
      }
      if (stockProductId != null && selected.units <= 0) {
        if (!oversellAllowed) {
          JOptionPane.showMessageDialog(this,
              AppLocal.getIntString("message.outofstock"),
              AppLocal.getIntString("message.title"),
              JOptionPane.WARNING_MESSAGE);
          return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
            AppLocal.getIntString("message.outofstock.override"),
            AppLocal.getIntString("message.title"),
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
      }
      ok = true;
      attInstanceId = selected.id;
      attInstanceDescription = selected.description;
      dispose();
      return;
    }

    StringBuilder description = new StringBuilder();
    itemslist.stream().map((item) -> item.getValue())
            .filter((value) -> (value != null && value.length() > 0))
            .forEach((value) -> {
              if (description.length() > 0) {
                description.append(", ");
              }
              description.append(value);
            });

    String id;

    if (description.length() == 0) {
      id = null;
    } else {

      try {

        id = (String) attsetinstExistsSent.find(attsetid, description.toString());

      } catch (BasicException ex) {
        log.error(ex.getMessage(), ex);
        return;
      }

      if (id == null) {
//            if (id == null ? (String.valueOf(description)) != null : !id.equals(String.valueOf(description))) {                
        // Now creates a new ATTRIBUTESETINSTANCE and returns the ID generated
        // to allow for ad-hoc user input i.e.: Serial No

        id = UUID.randomUUID().toString();

        try {
          attsetSave.exec(id, attsetid, description.toString());

          for (JProductAttEditI item : itemslist) {
            attinstSave.exec(UUID.randomUUID().toString(), id, item.getAttribute(), item.getValue());
          }

        } catch (BasicException ex) {
          log.error(ex.getMessage());
          return;
        }
      }
    }

    ok = true;
    attInstanceId = id;
    attInstanceDescription = description.toString();

    dispose();
  }//GEN-LAST:event_m_jButtonOKActionPerformed

  private void m_jButtonCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_m_jButtonCancelActionPerformed

    dispose();
  }//GEN-LAST:event_m_jButtonCancelActionPerformed

  // Variables declaration - do not modify//GEN-BEGIN:variables
  private javax.swing.JPanel jPanel1;
  private javax.swing.JPanel jPanel2;
  private javax.swing.JPanel jPanel3;
  private javax.swing.JPanel jPanel4;
  private javax.swing.JPanel jPanel5;
  private javax.swing.JButton m_jButtonCancel;
  private javax.swing.JButton m_jButtonOK;
  private com.unicenta.editor.JEditorKeys m_jKeys;
  // End of variables declaration//GEN-END:variables

}
