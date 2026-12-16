# Diploma thesis (MUST template)

Build (MiKTeX or TeX Live, pdfLaTeX):

    pdflatex main
    bibtex main
    pdflatex main
    pdflatex main

Or upload the folder to Overleaf with the pdfLaTeX compiler.

- Chapter 2: `Chapters/Chapter2.tex` (use-case diagram: `Figures/chapter2/usecase-tikz.tex`)
- Chapter 3: `Chapters/Chapter3.tex` (architecture diagram: `Figures/chapter3/arch-tikz.tex`)
- Everything still to write is marked with `\todo{...}` (shows as red "TODO:" in the PDF).
- Template fix: `MUST-Thesis.cls` line 193 used the undefined `\bffamily`; changed to `\bfseries`.
