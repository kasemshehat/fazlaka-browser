#!/bin/bash
cd "$(dirname "$0")" || exit 1

if ! command -v node >/dev/null 2>&1; then
  echo ""
  echo "Node.js مش متسطّب."
  echo "نزّل النسخة LTS من https://nodejs.org وبعدين شغّل الملف ده تاني."
  echo ""
  read -r -p "دوس Enter للخروج..." _
  exit 1
fi

if [ ! -d node_modules ]; then
  echo ""
  echo "أول تشغيل: بننزّل ملفات المتصفح... استنى شوية."
  echo ""
  npm install || { echo "فشل التنزيل. اتأكد من الإنترنت."; read -r -p "Enter للخروج..." _; exit 1; }
fi

npm start
