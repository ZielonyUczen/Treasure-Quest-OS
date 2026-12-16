import unittest
from signing_policy import configuration, verify_fingerprint

class TestSigning(unittest.TestCase):
    def test_empty(self):
        self.assertFalse(configuration('', '', ''))
    def test_partial(self):
        for args in [('key','',''), ('','pass','a'*64), ('key','pass',''), ('key','pass','x'*64)]:
            with self.assertRaises(ValueError): configuration(*args)
    def test_valid(self):
        self.assertTrue(configuration('key','pass','a'*64))
    def test_signature(self):
        line='Signer #1 certificate SHA-256 digest: '+ 'a'*64
        self.assertEqual(verify_fingerprint(line,'A'*64),'a'*64)
        for log in ['', line+'\nSigner #2 certificate SHA-256 digest: '+'b'*64, line.replace('a'*64,'b'*64),line+'\n'+line]:
            with self.assertRaises(ValueError): verify_fingerprint(log,'a'*64)
if __name__=='__main__': unittest.main()
