path = r'frontend/src/app/components/header/header.component.html'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

start_marker = '  <!-- ========================================================= -->\n  <!-- UNIVERSAL NOTIFICATION DETAILS POP-UP MODAL               -->\n  <!-- ========================================================= -->'
end_marker = '      </div>\n    </div>\n  </div>\n</header>'

assert start_marker in content, 'start_marker not found'
assert end_marker in content, 'end_marker not found'

start_idx = content.find(start_marker)
end_idx = content.find(end_marker) + len('      </div>\n    </div>\n  </div>')

modal_block = content[start_idx:end_idx].strip()
print('Modal block length:', len(modal_block))

# Remove modal from inside header
new_content = content[:start_idx] + '</header>' + content[end_idx + len('\n</header>'):]

# Update mobile-bottom-bar to have *ngIf="!selectedNotifForModal"
old_nav = '<nav class="mobile-bottom-bar" aria-label="Mobile Navigation">'
new_nav = '<nav class="mobile-bottom-bar" *ngIf="!selectedNotifForModal" aria-label="Mobile Navigation">'
assert old_nav in new_content, 'old_nav not found'
new_content = new_content.replace(old_nav, new_nav)

# Append modal at the end of the file
new_content = new_content.strip() + '\n\n' + modal_block + '\n'

with open(path, 'w', encoding='utf-8') as f:
    f.write(new_content)

print('Updated header.component.html successfully!')
