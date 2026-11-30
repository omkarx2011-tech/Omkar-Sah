#!/data/data/com.termux/files/usr/bin/bash
# Maya AI Assistant - GitHub Push Helper Script

cd /data/user/0/com.termux/files/home/.gemini/antigravity-cli/scratch/maya_assistant

echo "=================================================="
echo "   Maya AI Assistant - GitHub Push Helper"
echo "=================================================="
echo ""
echo "Remote Repo: https://github.com/omkarx2011-tech/Omkar-Sah.git"
echo ""
echo "Note: GitHub password ki jagah Personal Access Token (PAT) leta hai."
echo "Agar aapke paas token nahi hai: https://github.com/settings/tokens par jakar 'repo' & 'workflow' permissions ke sath generate karein."
echo ""
read -p "Apna GitHub Personal Access Token (PAT) enter karein (ya blank chhodkar Enter dabayein): " GH_TOKEN

if [ -n "$GH_TOKEN" ]; then
    echo "Pushing to GitHub..."
    git push "https://${GH_TOKEN}@github.com/omkarx2011-tech/Omkar-Sah.git" main
else
    git push -u origin main
fi

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ Success! Code GitHub par push ho chuka hai."
    echo "Ab https://github.com/omkarx2011-tech/Omkar-Sah/actions par jakar build progress dekhein."
else
    echo ""
    echo "❌ Push fail hua. Kripya apna Token aur permissions check karein."
fi
