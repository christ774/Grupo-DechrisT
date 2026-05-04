#!/bin/sh
#    uniCenta oPOS Touch Friendly Point of Sale designed for Touch Screen
#    Copyright (C) 2009-2017 uniCenta
#    http://sourceforge.net/projects/unicentaopos
#
#    This file is part of uniCenta oPOS.
#
#    uniCenta oPOS is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    uniCenta oPOS is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

DIRNAME=`dirname $0`
CP=$DIRNAME/unicentaopos.jar

CP=$CP:$DIRNAME/locales/
CP=$CP:$DIRNAME/reports/

# Select the library folder
case "`uname -s`" in
    Linux)
    case "`uname -m`" in
    i686) LIBRARYPATH=/lib/Linux/i686-unknown-linux-gnu;;
    ia64) LIBRARYPATH=/lib/Linux/ia64-unknown-linux-gnu;;
    x86_64|amd64) LIBRARYPATH=/lib/Linux/x86_64-unknown-linux-gnu;;
    esac;;
    SunOS)
    case "`uname -m`" in
    sparc32) LIBRARYPATH=/Solaris/sparc-solaris/sparc32-sun-solaris2.8;;
    sparc64) LIBRARYPATH=/Solaris/sparc-solaris/sparc64-sun-solaris2.8;;
    esac;;
Darwin) LIBRARYPATH=/lib/Mac_OS_X;;
CYGWIN*|MINGW32*) LIBRARYPATH=/lib/Windows/i368-mingw32;;
esac

# --- HiDPI auto-detection ---
# Lee Xft.dpi de X resources y calcula el factor de escala para Java2D.
# Este flag DEBE pasarse como -D al comando java (no via System.setProperty en runtime,
# porque Java2D ya inicializó cuando corre el código Java).
# Para forzar un valor específico: export UNICENTA_UI_SCALE=2.0 antes de lanzar.
if [ -z "$UNICENTA_UI_SCALE" ]; then
    XFTDPI=$(xrdb -query 2>/dev/null | grep -i '^Xft\.dpi:' | awk '{print $2}' | head -1)
    if   [ -n "$XFTDPI" ] && [ "$XFTDPI" -ge 240 ] 2>/dev/null; then UNICENTA_UI_SCALE=2.5
    elif [ -n "$XFTDPI" ] && [ "$XFTDPI" -ge 192 ] 2>/dev/null; then UNICENTA_UI_SCALE=2.0
    elif [ -n "$XFTDPI" ] && [ "$XFTDPI" -ge 144 ] 2>/dev/null; then UNICENTA_UI_SCALE=1.5
    elif [ -n "$XFTDPI" ] && [ "$XFTDPI" -ge 120 ] 2>/dev/null; then UNICENTA_UI_SCALE=1.25
    else UNICENTA_UI_SCALE=1.0
    fi
fi
# Construir flag solo si la escala es distinta de 1.0
if [ "$UNICENTA_UI_SCALE" = "1.0" ] || [ -z "$UNICENTA_UI_SCALE" ]; then
    HIDPI_FLAGS=""
else
    HIDPI_FLAGS="-Dsun.java2d.uiScale.enabled=true -Dsun.java2d.uiScale=$UNICENTA_UI_SCALE"
fi

# Leer locale desde unicentaopos.properties para pasarlo como flag JVM
# (ResourceBundle se carga antes de que la app configure el locale, así que hay que forzarlo aquí)
PROPS="$HOME/unicentaopos.properties"
LOCALE_LANG=$(grep "^user\.language=" "$PROPS" 2>/dev/null | cut -d'=' -f2 | tr -d '[:space:]')
LOCALE_COUNTRY=$(grep "^user\.country=" "$PROPS" 2>/dev/null | cut -d'=' -f2 | tr -d '[:space:]')
LOCALE_FLAGS=""
[ -n "$LOCALE_LANG" ]    && LOCALE_FLAGS="$LOCALE_FLAGS -Duser.language=$LOCALE_LANG"
[ -n "$LOCALE_COUNTRY" ] && LOCALE_FLAGS="$LOCALE_FLAGS -Duser.country=$LOCALE_COUNTRY"

# start uniCenta oPOS
# --add-opens flags required for WebLaf/XStream compatibility with Java 21+
java -cp $CP \
  -Xms256m -Xmx768m \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=50 \
  -XX:+UseStringDeduplication \
  -splash:unicenta_splash_dark.png \
  $HIDPI_FLAGS \
  $LOCALE_FLAGS \
  --add-opens java.base/java.util=ALL-UNNAMED \
  --add-opens java.base/java.lang=ALL-UNNAMED \
  --add-opens java.base/java.lang.reflect=ALL-UNNAMED \
  --add-opens java.base/java.text=ALL-UNNAMED \
  --add-opens java.desktop/java.awt=ALL-UNNAMED \
  --add-opens java.desktop/java.awt.font=ALL-UNNAMED \
  --add-opens java.desktop/sun.swing=ALL-UNNAMED \
  -Djava.library.path=$DIRNAME$LIBRARYPATH \
  -Ddirname.path=$DIRNAME/ \
  com.unicenta.pos.forms.StartPOS