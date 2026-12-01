"""Render the DOCX to PDF with Word and report the page count.

Word is the only renderer that will show the file the way a reviewer opening
the .docx will see it, so pagination is checked here rather than inferred.
"""
import os
import sys

import win32com.client

HERE = os.path.dirname(os.path.abspath(__file__))
DOCX = os.path.join(HERE, 'FitQuest_Final_Paper.docx')
PDF = os.path.join(HERE, 'FitQuest_Final_Paper_docx.pdf')

word = win32com.client.Dispatch('Word.Application')
word.Visible = False
word.DisplayAlerts = 0
try:
    doc = word.Documents.Open(DOCX, ReadOnly=False)
    doc.Fields.Update()
    doc.SaveAs(PDF, FileFormat=17)
    pages = doc.ComputeStatistics(2)
    words = doc.ComputeStatistics(0)
    print('pages:', pages)
    print('words:', words)
    doc.Close(False)
finally:
    word.Quit()
print('wrote', PDF)
