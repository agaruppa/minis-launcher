# Bundled fonts

All fonts in `app/src/main/res/font` are distributed under the SIL Open Font
License, Version 1.1 (see OFL.txt next to this file). Each `.ttf` carries the
same licence in its own `name` table (nameID 13 / 14) and was taken unchanged
from the My News project (`app/src/main/res/font`), which bundles the same OFL
files.

| File | Family | Copyright | Version / kind |
|---|---|---|---|
| `inter.ttf` | Inter Variable | Copyright 2016 The Inter Project Authors | 4.001, variable (wght 100-900, opsz 14-32) |
| `jost.ttf` | Jost | Copyright 2020 The Jost Project Authors (https://github.com/indestructible-type/Jost) | 3.710, variable (wght 100-900) |
| `poppins.ttf` | Poppins | Copyright 2020 The Poppins Project Authors (https://github.com/itfoundry/Poppins) | 4.004, static Regular |
| `literata.ttf` | Literata | Copyright 2017 The Literata Project Authors (https://github.com/googlefonts/literata) | 3.103, variable (wght 200-900, opsz 7-72) |
| `atkinson_hyperlegible.ttf` | Atkinson Hyperlegible | Copyright 2020 Braille Institute of America, Inc. | 1.006, static Regular |

The files are unmodified copies. The Inter, Jost and Literata files are
variable fonts, so the launcher picks the weight through `FontVariation`
settings instead of shipping one file per weight. Poppins and Atkinson
Hyperlegible ship a single Regular weight, so heavier styles fall back to the
closest available weight.

`josefin_sans_*.ttf` and `work_sans_*.ttf` are the fonts inherited from
OpenLauncher and keep their original licences (SIL OFL 1.1); they remain for
the clock font picker and the legacy typography.
