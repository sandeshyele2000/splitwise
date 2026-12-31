# Category illustrations

Original 64 × 64 SVGs using the same blue/yellow/ink/paper palette, curved paths,
rounded strokes and inset highlights as the navigation artwork. There are icons
for All, Food, Transport, Accommodation, Groceries, Utilities, Entertainment,
Shopping and Other. Their palette is identical on light and dark backgrounds.

Regenerate Android vectors and the light/dark preview with the shared exporter:

```sh
python3 assets/navigation/generate.py --source assets/categories --prefix se_category all food transport accommodation groceries utilities entertainment shopping other
```

The design system exposes SECategoryIcon and seCategoryIcon(). Runtime palette
changes use the same illustration palette as navigation. App category pickers
and the personal category chart legend consume these vectors untinted.
