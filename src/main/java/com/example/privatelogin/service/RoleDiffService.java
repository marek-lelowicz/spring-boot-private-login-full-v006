
package com.example.privatelogin.service;


import com.example.privatelogin.domain.Role;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class RoleDiffService {
    private final EntityManager em;

    public RoleDiffDto diff(Long roleId, Long revA, Long revB) {
        AuditReader reader = AuditReaderFactory.get(em);
        Role a = reader.find(Role.class, roleId, revA);
        Role b = reader.find(Role.class, roleId, revB);
        if (a == null && b == null) return RoleDiffDto.empty();
        return new RoleDiffDto(a, b,
                diffText(a != null ? a.getName() : null, b != null ? b.getName() : null),
                diffText(a != null ? a.getDisplayName() : null, b != null ? b.getDisplayName() : null),
                diffText(a != null ? a.getDescription() : null, b != null ? b.getDescription() : null),
                !Objects.equals(a != null && a.isActive(), b != null && b.isActive()));
    }


    private String diffText(String oldText, String newText) {
        if (Objects.equals(oldText, newText)) return safeHtml(oldText);

        String[] oldW = (oldText == null ? new String[]{} : oldText.split("\\s+"));
        String[] newW = (newText == null ? new String[]{} : newText.split("\\s+"));

        // LCS (Longest Common Subsequence) dla prostego word-level diff
        int[][] dp = new int[oldW.length + 1][newW.length + 1];
        for (int i = oldW.length - 1; i >= 0; i--) {
            for (int j = newW.length - 1; j >= 0; j--) {
                dp[i][j] = oldW[i].equals(newW[j])
                        ? dp[i + 1][j + 1] + 1
                        : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }

        List<String> out = new ArrayList<>();
        int i = 0, j = 0;
        while (i < oldW.length && j < newW.length) {
            if (oldW[i].equals(newW[j])) {
                out.add(escape(oldW[i]));
                i++; j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                out.add("<del class='diff-del'>" + escape(oldW[i]) + "</del>");
                i++;
            } else {
                out.add("<ins class='diff-add'>" + escape(newW[j]) + "</ins>");
                j++;
            }
        }
        while (i < oldW.length) {
            out.add("<del class='diff-del'>" + escape(oldW[i]) + "</del>");
            i++;
        }
        while (j < newW.length) {
            out.add("<ins class='diff-add'>" + escape(newW[j]) + "</ins>");
            j++;
        }

        return String.join(" ", out);
    }


    public List<FieldChange> changedOnly(Long roleId, Long revA, Long revB) {
        AuditReader reader = AuditReaderFactory.get(em);
        Role a = reader.find(Role.class, roleId, revA);
        Role b = reader.find(Role.class, roleId, revB);
        List<FieldChange> changes = new ArrayList<>();
        addIfChanged(changes, "name", a != null ? a.getName() : null, b != null ? b.getName() : null, FieldType.TEXT);
        addIfChanged(changes, "displayName", a != null ? a.getDisplayName() : null, b != null ? b.getDisplayName() : null, FieldType.TEXT);
        addIfChanged(changes, "description", a != null ? a.getDescription() : null, b != null ? b.getDescription() : null, FieldType.TEXT);
        addIfChanged(changes, "active", a != null ? String.valueOf(a.isActive()) : null, b != null ? String.valueOf(b.isActive()) : null, FieldType.BOOLEAN);
        return changes;
    }


    private String escape(String s) { return s == null ? "" : s.replace("<","&lt;").replace(">","&gt;"); }
    private String safeHtml(String s) { return escape(s); }

    public static class RoleDiffDto {
        public final Role oldRole;
        public final Role newRole;
        public final String nameHtml;
        public final String displayNameHtml;
        public final String descriptionHtml;
        public final boolean activeChanged;

        public RoleDiffDto(Role oldRole, Role newRole, String nameHtml, String displayNameHtml, String descriptionHtml, boolean activeChanged) {
            this.oldRole = oldRole; this.newRole = newRole;
            this.nameHtml = nameHtml; this.displayNameHtml = displayNameHtml; this.descriptionHtml = descriptionHtml; this.activeChanged = activeChanged;
        }
        public static RoleDiffDto empty() { return new RoleDiffDto(null,null,"","","",false); }
    }

    private void addIfChanged(List<FieldChange> changes, String field, String oldVal, String newVal, FieldType type) {
        if (!Objects.equals(oldVal, newVal)) {
            String html = (type == FieldType.TEXT) ? diffText(oldVal, newVal) : null;
            changes.add(new FieldChange(field, oldVal, newVal, type, html));
        }
    }

    public enum FieldType { TEXT, BOOLEAN }

    public static class FieldChange {
        public final String fieldName;
        public final String oldValue;
        public final String newValue;
        public final FieldType type;
        public final String diffHtml; // only for TEXT
        public FieldChange(String fieldName, String oldValue, String newValue, FieldType type, String diffHtml) {
            this.fieldName = fieldName; this.oldValue = oldValue; this.newValue = newValue; this.type = type; this.diffHtml = diffHtml;
        }
    }
}
