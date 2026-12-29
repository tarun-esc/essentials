#!/system/bin/sh
dev=""
for dir in /sys/class/input/event*; do
    if [ "$(cat "$dir/device/name" 2>/dev/null)" = "gpio-keys" ]; then
        dev="/dev/input/${dir##*/}"
        break
    fi
done
if [ -z "$dev" ]; then
    echo "Could not find gpio-keys."
    exit 1
fi
echo "Listening for scan 250 on $dev."
getevent -l "$dev" | while read -r type code edge rest; do
    [ "$type" = EV_KEY ] || continue
    [ "$code" = 00fa ] || [ "$code" = 00FA ] || continue
    case "$edge" in
        DOWN|UP)
            am broadcast --user current --receiver-foreground -a com.tarunesc.essentials.OFF_KEY -n com.tarunesc.essentials/.OffReceiver --es edge "$edge" >/dev/null
            ;;
    esac
done
