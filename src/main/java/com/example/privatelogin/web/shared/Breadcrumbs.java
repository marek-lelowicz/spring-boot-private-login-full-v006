
package com.example.privatelogin.web.shared;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
@ToString
@Getter
public class Breadcrumbs {
    private final List<Crumb> items = new ArrayList<>();
    public Breadcrumbs add(String label, String href, String icon) {
        this.items.add(new Crumb(label, href, icon));
        return this;
    }
    public List<Crumb> getItems() { return Collections.unmodifiableList(items); }
}

@ToString
@RequiredArgsConstructor
@Getter
class Crumb {
    private final String label;
    private final String href;   // może być null dla bieżącej strony
    private final String icon;   // klasy ikony Bootstrap Icons, np. "bi bi-gear"
}
