#!/bin/zsh

for i in {0..9}; do
  python3 bot.py --email=user$i@example.com --password=password$i > bot$i.log 2>&1 &
done

wait
