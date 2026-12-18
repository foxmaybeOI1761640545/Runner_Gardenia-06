"""Preserve actual Python unittest events as JUnit XML, including failures and errors."""
import os,time,unittest,xml.etree.ElementTree as E
from pathlib import Path
class Result(unittest.TextTestResult):
 def __init__(self,*a,**k):super().__init__(*a,**k);self.rows=[];self.started={};self.elements={}
 def startTest(self,test):
  super().startTest(test);self.started[test.id()]=time.monotonic();row=E.Element('testcase',classname=test.__class__.__module__+'.'+test.__class__.__name__,name=test._testMethodName);self.rows.append(row);self.elements[test.id()]=row
 def stopTest(self,test):self.elements[test.id()].set('time',str(time.monotonic()-self.started[test.id()]));super().stopTest(test)
 def addFailure(self,test,err):super().addFailure(test,err);E.SubElement(self.elements[test.id()],'failure').text=self._exc_info_to_string(err,test)
 def addError(self,test,err):super().addError(test,err);E.SubElement(self.elements[test.id()],'error').text=self._exc_info_to_string(err,test)
 def addSkip(self,test,reason):super().addSkip(test,reason);E.SubElement(self.elements[test.id()],'skipped',message=reason)
if __name__=='__main__':
 suite=unittest.defaultTestLoader.discover('.github/tests');r=unittest.TextTestRunner(verbosity=2,resultclass=Result).run(suite)
 out=Path('build/reports/p092/python');out.mkdir(parents=True,exist_ok=True);root=E.Element('testsuite',name='python-helper-regression',tests=str(r.testsRun),failures=str(len(r.failures)),errors=str(len(r.errors)),skipped=str(len(r.skipped)));root.extend(r.rows);E.ElementTree(root).write(out/'TEST-python.xml',encoding='utf-8',xml_declaration=True)
 if not r.wasSuccessful() or r.testsRun==0:raise SystemExit(1)
